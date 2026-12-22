package dev.h1s97x.cnbpocket.core.net

import okhttp3.Cache
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.nio.file.Path

class HttpCacheStoreTest {
    private lateinit var tempRoot: Path
    private lateinit var root: File
    private var store: HttpCacheStore? = null

    @Before
    fun prepare() {
        tempRoot = Files.createTempDirectory("cnb-cache-test")
        root = File(tempRoot.toFile(), HTTP_CACHE_DIR).apply { mkdirs() }
    }

    @After
    fun cleanup() {
        runCatching { store?.clearAll() }
        runCatching { tempRoot.toFile().deleteRecursively() }
    }

    @Test
    fun cacheBudgetIsTenMebibytesPerPartition() {
        assertEquals(10L * 1024 * 1024, HTTP_CACHE_MAX_BYTES)
        val created = HttpCacheStore(root)
        store = created
        val cache = created.cacheFor("cnb.cool", "user:alice")

        assertEquals(HTTP_CACHE_MAX_BYTES, cache.maxSize())
        assertEquals(created.partitionDir("cnb.cool").canonicalFile, cache.directory.canonicalFile)
    }

    @Test
    fun partitionNamesAreDeterministicSafeAndIsolatedPerHost() {
        val publicHost = "cnb.cool"
        val privateHost = "https://api.private.example/company/repo"

        assertEquals(httpCachePartitionName(publicHost), httpCachePartitionName("cnb.cool"))
        assertNotEquals(httpCachePartitionName(publicHost), httpCachePartitionName(privateHost))
        for (host in listOf(publicHost, privateHost, "", "../escape", "a/b")) {
            val name = httpCachePartitionName(host)
            assertTrue(name, Regex("host-[0-9a-f]{16}").matches(name))
        }
        assertNotEquals(
            httpCachePartitionDir(root, publicHost).canonicalFile,
            httpCachePartitionDir(root, privateHost).canonicalFile,
        )
    }

    @Test
    fun ownerIdentityUsesUsernameOrHashedTokenButNeverRawToken() {
        val rawToken = "super-secret-token-value"
        assertEquals("user:alice", httpCacheOwner("alice", rawToken))
        assertEquals("user:alice", httpCacheOwner("  alice  ", rawToken))
        assertEquals("user:bob", httpCacheOwner("bob", rawToken))

        val tokenOwner = httpCacheOwner(null, rawToken)
        assertFalse(tokenOwner.contains(rawToken))
        assertTrue(Regex("token:[0-9a-f]{16}").matches(tokenOwner))
        assertEquals(tokenOwner, httpCacheOwner("  ", rawToken))
        assertNotEquals(tokenOwner, httpCacheOwner(null, "another-secret-token"))
    }

    @Test
    fun reconcileSameOwnerKeepsDataAndOwnerChangeClearsPartition() {
        val created = HttpCacheStore(root)
        store = created
        val hostId = "cnb.cool"
        val first = created.cacheFor(hostId, "user:alice")
        val dir = created.partitionDir(hostId)
        val sentinel = File(dir, "cached-response.txt").apply { writeText("alice-data") }
        assertTrue(sentinel.isFile)

        assertFalse(created.reconcile(hostId, "user:alice"))
        assertTrue(sentinel.isFile)
        assertEquals("alice-data", sentinel.readText())
        assertFalse(first.isClosed)

        // A fresh store (app restart) must still detect the persisted owner change.
        val restarted = HttpCacheStore(root)
        store = restarted
        assertTrue(restarted.reconcile(hostId, "user:bob"))
        assertFalse(sentinel.exists())
        assertFalse(restarted.reconcile(hostId, "user:bob"))

        val bobCache = restarted.cacheFor(hostId, "user:bob")
        assertEquals(dir.canonicalFile, bobCache.directory.canonicalFile)
        assertEquals(HTTP_CACHE_MAX_BYTES, bobCache.maxSize())
        assertFalse(File(dir, "cached-response.txt").exists())
        assertTrue(created.ownerFileForTest(hostId).isFile)
    }

    @Test
    fun ownerChangeClosesLiveCacheHandleAndRemovesOldFiles() {
        val created = HttpCacheStore(root)
        store = created
        val hostId = "cnb.cool"
        val aliceCache = created.cacheFor(hostId, "user:alice")
        val marker = File(created.partitionDir(hostId), "journal-sentinel").apply { writeText("x") }

        assertTrue(created.reconcile(hostId, "user:bob"))
        assertFalse(marker.exists())
        assertTrue(created.partitionDir(hostId).let { dir -> !dir.exists() || dir.listFiles().isNullOrEmpty() })

        val bobCache = created.cacheFor(hostId, "user:bob")
        assertTrue(aliceCache.isClosed)
        assertEquals(aliceCache.directory.canonicalFile, bobCache.directory.canonicalFile)
        assertEquals(created.partitionDir(hostId).canonicalFile, bobCache.directory.canonicalFile)
        assertFalse(created.reconcile(hostId, "user:bob"))
        assertNotNull(created.cacheFor(hostId, "user:bob"))
    }

    @Test
    fun clearHostRemovesOnlyTargetPartitionAndClearAllRemovesRoot() {
        val created = HttpCacheStore(root)
        store = created
        val publicHost = "cnb.cool"
        val privateHost = "https://api.private.example/"

        val publicCache = created.cacheFor(publicHost, "user:alice")
        val privateCache = created.cacheFor(privateHost, "user:bob")
        val publicSentinel = File(created.partitionDir(publicHost), "public.txt").apply { writeText("p") }
        val privateSentinel = File(created.partitionDir(privateHost), "private.txt").apply { writeText("q") }

        created.clearHost(publicHost)
        assertFalse(publicSentinel.exists())
        assertFalse(created.partitionDir(publicHost).exists())
        assertFalse(created.ownerFileForTest(publicHost).exists())
        assertTrue(publicCache.isClosed)
        assertTrue(privateSentinel.isFile)
        assertTrue(privateCache.directory.isDirectory)

        created.clearAll()
        assertFalse(root.exists())
        assertTrue(privateCache.isClosed)
    }

    @Test
    fun initRemovesLegacyUnpartitionedEntriesButKeepsKnownPartitions() {
        val hostId = "cnb.cool"
        val legacyDir = File(root, "journal").apply { mkdirs() }
        val legacyFile = File(legacyDir, "legacy.0").apply { writeText("old") }
        val strayFile = File(root, "stray.tmp").apply { writeText("stray") }
        val partitionDir = httpCachePartitionDir(root, hostId).apply { mkdirs() }
        val partitionSentinel = File(partitionDir, "keep.txt").apply { writeText("keep") }
        val ownerMarker = File(root, httpCachePartitionName(hostId) + ".owner").apply { writeText("user:alice") }

        val created = HttpCacheStore(root)
        store = created

        assertFalse(legacyFile.exists())
        assertFalse(legacyDir.exists())
        assertFalse(strayFile.exists())
        assertTrue(partitionSentinel.isFile)
        assertTrue(ownerMarker.isFile)
        assertFalse(created.reconcile(hostId, "user:alice"))
        assertTrue(partitionSentinel.isFile)
    }

    private fun HttpCacheStore.ownerFileForTest(hostId: String): File =
        File(root, httpCachePartitionName(hostId) + ".owner")
}
