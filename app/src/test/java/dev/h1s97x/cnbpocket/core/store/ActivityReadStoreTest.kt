package dev.h1s97x.cnbpocket.core.store

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class ActivityReadStoreTest {
    private val hostId = "cnb.cool"
    private lateinit var context: Context
    private lateinit var prefs: SharedPreferences
    private lateinit var store: ActivityReadStore

    @Before
    fun prepare() {
        context = RuntimeEnvironment.getApplication()
        prefs = context.getSharedPreferences("cnb_activity_read", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        store = ActivityReadStore(context)
    }

    @Test
    fun accountsOnSameHostKeepSingleAndBulkReadRecordsSeparate() {
        store.markRead(hostId, "alice", "PushEvent:1")
        assertTrue(store.isRead(hostId, "alice", "PushEvent:1"))
        assertFalse(store.isRead(hostId, "bob", "PushEvent:1"))

        store.markAllRead(hostId, "bob", setOf("IssueEvent:2", "IssueEvent:3"))
        for (eventKey in setOf("IssueEvent:2", "IssueEvent:3")) {
            assertTrue(store.isRead(hostId, "bob", eventKey))
            assertFalse(store.isRead(hostId, "alice", eventKey))
        }
        assertTrue(store.isRead(hostId, "alice", "PushEvent:1"))
        assertFalse(store.isRead(hostId, "bob", "PushEvent:1"))
    }

    @Test
    fun sameUsernameOnDifferentHostsKeepsReadRecordsSeparate() {
        val otherHost = "https://api.private.example/"
        store.markRead(hostId, "alice", "PushEvent:1")
        store.markAllRead(otherHost, "alice", setOf("IssueEvent:2", "IssueEvent:3"))

        assertTrue(store.isRead(hostId, "alice", "PushEvent:1"))
        assertFalse(store.isRead(otherHost, "alice", "PushEvent:1"))
        for (eventKey in setOf("IssueEvent:2", "IssueEvent:3")) {
            assertTrue(store.isRead(otherHost, "alice", eventKey))
            assertFalse(store.isRead(hostId, "alice", eventKey))
        }
    }

    @Test
    fun recreatedStoreRestoresOnlyTheMatchingAccountRecords() {
        store.markRead(hostId, "alice", "PushEvent:1")
        store.markAllRead(hostId, "alice", setOf("IssueEvent:2", "IssueEvent:3"))
        store.markRead(hostId, "bob", "PushEvent:4")
        val restored = ActivityReadStore(context)

        for (eventKey in setOf("PushEvent:1", "IssueEvent:2", "IssueEvent:3")) {
            assertTrue(restored.isRead(hostId, "alice", eventKey))
            assertFalse(restored.isRead(hostId, "bob", eventKey))
        }
        assertTrue(restored.isRead(hostId, "bob", "PushEvent:4"))
        assertFalse(restored.isRead(hostId, "alice", "PushEvent:4"))
        assertEquals(
            setOf("PushEvent:1", "IssueEvent:2", "IssueEvent:3"),
            prefs.getStringSet("read:v2:${hostId.length}:$hostId:alice", emptySet()),
        )
        assertEquals(
            setOf("PushEvent:4"),
            prefs.getStringSet("read:v2:${hostId.length}:$hostId:bob", emptySet()),
        )
    }

    @Test
    fun legacyHostRecordsAreNotAssignedToAnyNewAccount() {
        val legacy = setOf("PushEvent:1", "IssueEvent:2")
        prefs.edit().putStringSet("read_$hostId", legacy).apply()
        val restored = ActivityReadStore(context)

        for (username in listOf("alice", "bob")) {
            for (eventKey in legacy) {
                assertFalse(restored.isRead(hostId, username, eventKey))
            }
        }
        restored.markRead(hostId, "alice", "PushEvent:3")
        val reopened = ActivityReadStore(context)
        assertTrue(reopened.isRead(hostId, "alice", "PushEvent:3"))
        assertFalse(reopened.isRead(hostId, "bob", "PushEvent:3"))
        for (eventKey in legacy) {
            assertFalse(reopened.isRead(hostId, "alice", eventKey))
            assertFalse(reopened.isRead(hostId, "bob", eventKey))
        }
        assertEquals(legacy, prefs.getStringSet("read_$hostId", emptySet()))
    }

    @Test
    fun nullEmptyAndBlankUsernamesNeitherReadNorPersistRecords() {
        store.markRead(hostId, "alice", "PushEvent:1")
        val before = prefs.all.toMap()

        for (username in listOf<String?>(null, "", " \t")) {
            assertFalse(store.isRead(hostId, username, "PushEvent:1"))
            store.markRead(hostId, username, "PushEvent:2")
            store.markAllRead(hostId, username, setOf("IssueEvent:3", "IssueEvent:4"))
            assertFalse(store.isRead(hostId, username, "PushEvent:2"))
            assertFalse(store.isRead(hostId, username, "IssueEvent:3"))
            assertEquals(before, prefs.all)
        }
        val restored = ActivityReadStore(context)
        assertTrue(restored.isRead(hostId, "alice", "PushEvent:1"))
        for (eventKey in setOf("PushEvent:2", "IssueEvent:3", "IssueEvent:4")) {
            assertFalse(restored.isRead(hostId, "alice", eventKey))
        }
    }
}
