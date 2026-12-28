package dev.h1s97x.cnbpocket.core.session

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionScopeTest {
    private val host = CnbHost.CNB_COOL

    @Test
    fun activateInvalidatesClientsAndPublishesSnapshot() {
        val fixtures = Fixtures()
        val attempt = fixtures.scope.beginLogin()
        val tokens = StoredTokens("test-only-token", username = "alice")

        val session = fixtures.scope.activate(host, tokens, attempt)

        assertEquals(1, fixtures.invalidations)
        assertSame(session, fixtures.scope.current())
        assertSame(tokens, fixtures.scope.snapshot()?.tokens)
        assertSame(session, fixtures.scope.snapshotState.value?.session)
        assertTrue(fixtures.cleared.isEmpty())
    }

    @Test
    fun staleLoginAttemptDoesNotInvalidateClients() {
        val fixtures = Fixtures()
        val stale = fixtures.scope.beginLogin()
        fixtures.scope.beginLogin()

        assertNull(fixtures.scope.activate(host, StoredTokens("stale"), stale))
        assertEquals(0, fixtures.invalidations)
        assertSame(fixtures.initial, fixtures.scope.snapshot())
    }

    @Test
    fun invalidateOnlyInvalidatesOnCasSuccess() {
        val fixtures = Fixtures()
        val current = requireNotNull(fixtures.scope.snapshot())
        val stale = SessionSnapshot(current.session, StoredTokens("old"), current.revision - 1)

        assertTrue(fixtures.scope.invalidate(current))
        assertEquals(1, fixtures.invalidations)
        assertFalse(fixtures.scope.invalidate(stale))
        assertEquals(1, fixtures.invalidations)
    }

    @Test
    fun signOutInvalidatesClientsAndClearsAccountDataOnce() = runBlocking {
        val fixtures = Fixtures()
        val ended = fixtures.scope.signOut()

        assertSame(fixtures.initial, ended)
        assertEquals(1, fixtures.invalidations)
        assertEquals(listOf(host.id to "alice"), fixtures.cleared)
        assertNull(fixtures.scope.snapshot())
    }

    private inner class Fixtures {
        var invalidations = 0
            private set
        val cleared = mutableListOf<Pair<String, String?>>()
        val sessions = SessionManager(
            initialHost = host,
            initialTokens = StoredTokens("test-only-token", username = "alice"),
            persist = { _, _ -> },
            clear = {},
        )
        val scope = SessionScope(
            sessions = sessions,
            clients = object : ClientInvalidator {
                override fun invalidateClients() { invalidations++ }
            },
            clearAccountData = { hostId, username -> cleared += hostId to username },
        )
        val initial = requireNotNull(sessions.snapshot())
    }
}
