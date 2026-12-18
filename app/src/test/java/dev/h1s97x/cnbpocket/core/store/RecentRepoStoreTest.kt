package dev.h1s97x.cnbpocket.core.store

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class RecentRepoStoreTest {
    private val hostId = "cnb.cool"
    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var store: RecentRepoStore

    @Before
    fun prepare() {
        context = RuntimeEnvironment.getApplication()
        prefs = context.getSharedPreferences("cnb_recent_repos", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        store = RecentRepoStore(context)
    }

    @Test
    fun recordsNewestFirstNormalizesPathAndDeduplicates() {
        store.record(hostId, "alice", "group/a", now = 100)
        store.record(hostId, "alice", "group/b", now = 200)
        store.record(hostId, "alice", "/group/a/", now = 300)

        assertEquals(
            listOf(RecentRepo("group/a", 300), RecentRepo("group/b", 200)),
            store.list(hostId, "alice"),
        )
        assertEquals(listOf("group/a", "group/b"), RecentRepoStore(context).list(hostId, "alice").map { it.repo })
    }

    @Test
    fun accountsAndHostsAreIsolated() {
        store.record(hostId, "alice", "group/a", now = 100)
        store.record(hostId, "bob", "group/b", now = 100)
        store.record("https://api.private.example/", "alice", "group/c", now = 100)

        assertEquals(listOf("group/a"), store.list(hostId, "alice").map { it.repo })
        assertEquals(listOf("group/b"), store.list(hostId, "bob").map { it.repo })
        assertEquals(listOf("group/c"), store.list("https://api.private.example/", "alice").map { it.repo })
        assertTrue(store.list(hostId, "carol").isEmpty())
        assertTrue(store.list("https://api.other.example/", "alice").isEmpty())
    }

    @Test
    fun boundedToThirtyNewestEntriesPerAccount() {
        for (index in 1..35) {
            store.record(hostId, "alice", "group/r$index", now = index.toLong())
        }
        val listed = store.list(hostId, "alice")

        assertEquals(RecentRepoStore.MAX_ENTRIES, listed.size)
        assertEquals("group/r35", listed.first().repo)
        assertEquals("group/r6", listed.last().repo)
        assertTrue(listed.none { it.repo == "group/r5" || it.repo == "group/r1" })

        store.record(hostId, "alice", "group/r1", now = 1000)
        val refreshed = store.list(hostId, "alice")
        assertEquals(RecentRepoStore.MAX_ENTRIES, refreshed.size)
        assertEquals(RecentRepo("group/r1", 1000), refreshed.first())
    }

    @Test
    fun nullBlankIdentityAndBlankRepoNeitherReadNorPersist() {
        store.record(hostId, "alice", "group/a", now = 100)
        val before = prefs.all.toMap()

        for (username in listOf<String?>(null, "", " \t")) {
            store.record(hostId, username, "group/b", now = 200)
            store.clearFor(hostId, username)
            assertTrue(store.list(hostId, username).isEmpty())
        }
        store.record(hostId, "alice", "  ", now = 200)
        store.record(hostId, "alice", "///", now = 200)
        store.record("", "alice", "group/c", now = 200)
        assertEquals(before, prefs.all)
        assertTrue(store.list("", "alice").isEmpty())
    }

    @Test
    fun legacyUnknownOwnerRecordsAreNeverMigrated() {
        prefs.edit()
            .putString("recent:$hostId:alice", "[\"group/legacy\"]")
            .putString("recent:legacy", "[\"group/older\"]")
            .apply()

        assertTrue(store.list(hostId, "alice").isEmpty())
        assertTrue(store.list(hostId, "bob").isEmpty())
        store.record(hostId, "alice", "group/a", now = 100)
        assertEquals(listOf("group/a"), RecentRepoStore(context).list(hostId, "alice").map { it.repo })
    }

    @Test
    fun clearForClearsOnlyMatchingAccountAndClearAllRemovesEverything() {
        store.record(hostId, "alice", "group/a", now = 100)
        store.record(hostId, "bob", "group/b", now = 100)
        store.record("https://api.private.example/", "alice", "group/c", now = 100)

        store.clearFor(hostId, "alice")
        assertTrue(store.list(hostId, "alice").isEmpty())
        assertEquals(listOf("group/b"), store.list(hostId, "bob").map { it.repo })
        assertEquals(listOf("group/c"), store.list("https://api.private.example/", "alice").map { it.repo })

        store.clearForAccount(hostId, "bob")
        assertTrue(store.list(hostId, "bob").isEmpty())

        store.record(hostId, "alice", "group/d", now = 100)
        store.clearAll()
        assertTrue(prefs.all.isEmpty())
    }
}
