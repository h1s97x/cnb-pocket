package dev.h1s97x.cnbpocket.core.store

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class ReadingPositionStoreTest {
    private val hostId = "cnb.cool"
    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var store: ReadingPositionStore

    @Before
    fun prepare() {
        context = RuntimeEnvironment.getApplication()
        prefs = context.getSharedPreferences("cnb_reading_positions", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        store = ReadingPositionStore(context)
    }

    @Test
    fun savesAndRestoresPositionPerRepoRefAndPath() {
        store.save(hostId, "alice", "group/pocket", "main", "src/A.kt", index = 42, offset = 3, now = 100)

        val restored = ReadingPositionStore(context).load(hostId, "alice", "group/pocket", "main", "src/A.kt")
        assertEquals(ReadingPosition("group/pocket", "main", "src/A.kt", 42, 3, 100), restored)
        assertNull(store.load(hostId, "alice", "group/pocket", "dev", "src/A.kt"))
        assertNull(store.load(hostId, "alice", "group/pocket", "main", "src/B.kt"))
        assertNull(store.load(hostId, "alice", "group/other", "main", "src/A.kt"))

        store.save(hostId, "alice", "/group/pocket/", "main", "src/A.kt", index = 50, now = 200)
        val updated = store.load(hostId, "alice", "group/pocket", "main", "src/A.kt")
        assertEquals(ReadingPosition("group/pocket", "main", "src/A.kt", 50, 0, 200), updated)
    }

    @Test
    fun nullAndBlankRefNormalizeToSameEntryAndDirectoryRootPathIsAllowed() {
        store.save(hostId, "alice", "group/pocket", null, "", index = 7, now = 100)

        val byNull = store.load(hostId, "alice", "group/pocket", null, "")
        val byEmpty = store.load(hostId, "alice", "group/pocket", "", "/")
        assertEquals(ReadingPosition("group/pocket", "", "", 7, 0, 100), byNull)
        assertEquals(byNull, byEmpty)
    }

    @Test
    fun accountsAndHostsAreIsolated() {
        store.save(hostId, "alice", "group/a", "main", "README.md", index = 1, now = 100)
        store.save(hostId, "bob", "group/a", "main", "README.md", index = 2, now = 100)
        store.save("https://api.private.example/", "alice", "group/a", "main", "README.md", index = 3, now = 100)

        assertEquals(1, store.load(hostId, "alice", "group/a", "main", "README.md")?.index)
        assertEquals(2, store.load(hostId, "bob", "group/a", "main", "README.md")?.index)
        assertEquals(
            3,
            store.load("https://api.private.example/", "alice", "group/a", "main", "README.md")?.index,
        )
        assertNull(store.load(hostId, "carol", "group/a", "main", "README.md"))
    }

    @Test
    fun blankIdentityOrRepoDoesNotReadOrPersist() {
        store.save(hostId, "alice", "group/a", "main", "README.md", index = 1, now = 100)
        val before = prefs.all.toMap()

        for (username in listOf<String?>(null, "", " \t")) {
            store.save(hostId, username, "group/b", "main", "README.md", index = 2, now = 200)
            store.clearFor(hostId, username)
            assertNull(store.load(hostId, username, "group/a", "main", "README.md"))
        }
        store.save("", "alice", "group/b", "main", "README.md", index = 2, now = 200)
        store.save(hostId, "alice", " ", "main", "README.md", index = 2, now = 200)
        assertEquals(before, prefs.all)
    }

    @Test
    fun boundedToMaxEntriesPerAccount() {
        for (index in 1..(ReadingPositionStore.MAX_ENTRIES + 5)) {
            store.save(hostId, "alice", "group/pocket", "main", "file-$index.kt", index = index, now = index.toLong())
        }

        for (dropped in 1..5) {
            assertNull(store.load(hostId, "alice", "group/pocket", "main", "file-$dropped.kt"))
        }
        val kept = store.load(hostId, "alice", "group/pocket", "main", "file-6.kt")
        assertNotNull(kept)
        assertEquals(6, kept?.index)
        assertNotNull(store.load(hostId, "alice", "group/pocket", "main", "file-${ReadingPositionStore.MAX_ENTRIES + 5}.kt"))

        store.save(hostId, "bob", "group/pocket", "main", "file-1.kt", index = 9, now = 999)
        assertEquals(9, store.load(hostId, "bob", "group/pocket", "main", "file-1.kt")?.index)
    }

    @Test
    fun clearForClearsOnlyTargetAccountAndClearAllRemovesEverything() {
        store.save(hostId, "alice", "group/a", "main", "README.md", index = 1, now = 100)
        store.save(hostId, "bob", "group/a", "main", "README.md", index = 2, now = 100)
        store.save("https://api.private.example/", "alice", "group/a", "main", "README.md", index = 3, now = 100)

        store.clearFor(hostId, "alice")
        assertNull(store.load(hostId, "alice", "group/a", "main", "README.md"))
        assertEquals(2, store.load(hostId, "bob", "group/a", "main", "README.md")?.index)
        assertEquals(
            3,
            store.load("https://api.private.example/", "alice", "group/a", "main", "README.md")?.index,
        )

        store.clearForAccount(hostId, "bob")
        assertNull(store.load(hostId, "bob", "group/a", "main", "README.md"))
        assertTrue(prefs.all.isNotEmpty())

        store.clearAll()
        assertTrue(prefs.all.isEmpty())
    }
}
