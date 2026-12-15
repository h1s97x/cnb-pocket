package dev.h1s97x.cnbpocket.core.oauth

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.session.SessionSnapshot
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionRefreshTest {
    private val host = CnbHost(
        id = "session-test.invalid",
        label = "Session test host",
        apiBase = "https://api.session-test.invalid/",
        webBase = "https://session-test.invalid",
    )

    @Test
    fun concurrentUnauthorizedRequestsShareOneRefreshAndSnapshot() = runBlocking {
        val memory = MemorySession()
        val response = CompletableDeferred<StoredTokens>()
        var refreshCalls = 0
        val manager = OAuthTokenManager(memory.sessions) { stored ->
            refreshCalls++
            assertSame(memory.initial.tokens, stored)
            response.await()
        }

        // UNDISPATCHED reaches the response gate (or mutex) before async returns.
        val first = async(start = CoroutineStart.UNDISPATCHED) { manager.refresh(memory.initial) }
        val second = async(start = CoroutineStart.UNDISPATCHED) { manager.refresh(memory.initial) }
        assertEquals(1, refreshCalls)
        assertFalse(first.isCompleted)
        assertFalse(second.isCompleted)

        val refreshedTokens = tokens("account-a-refreshed")
        response.complete(refreshedTokens)
        val refreshed = requireNotNull(first.await())
        assertSame(refreshed, second.await())
        assertSame(refreshed, memory.sessions.snapshot())
        assertSame(memory.initial.session, refreshed.session)
        assertEquals(memory.initial.revision + 1, refreshed.revision)
        assertSame(refreshedTokens, refreshed.tokens)
        assertSame(refreshedTokens, memory.persistedTokens)
        assertEquals(1, refreshCalls)
        assertEquals(1, memory.persistCalls)
        assertTrue(memory.clearedHosts.isEmpty())
    }

    @Test
    fun successfulRefreshAfterSignOutDoesNotRestoreCredentials() = runBlocking {
        val memory = MemorySession()
        val response = CompletableDeferred<StoredTokens>()
        val manager = OAuthTokenManager(memory.sessions) { response.await() }
        val refresh = async(start = CoroutineStart.UNDISPATCHED) { manager.refresh(memory.initial) }
        assertFalse(refresh.isCompleted)

        assertSame(memory.initial, memory.sessions.signOut())
        assertNull(memory.persistedTokens)
        response.complete(tokens("account-a-late-refresh"))

        assertNull(refresh.await())
        assertNull(memory.sessions.snapshot())
        assertNull(memory.sessions.snapshot(memory.initial.session))
        assertNull(memory.persistedTokens)
        assertEquals(0, memory.persistCalls)
        assertEquals(listOf(host.id), memory.clearedHosts)
    }

    @Test
    fun successfulOldRefreshCannotOverwriteNewAccountOnSameHost() = runBlocking {
        val memory = MemorySession()
        val response = CompletableDeferred<StoredTokens>()
        val manager = OAuthTokenManager(memory.sessions) { response.await() }
        val refresh = async(start = CoroutineStart.UNDISPATCHED) { manager.refresh(memory.initial) }
        assertFalse(refresh.isCompleted)

        val newTokens = tokens("account-b")
        val newSession = requireNotNull(memory.sessions.activate(host, newTokens, memory.sessions.beginLogin()))
        val newSnapshot = requireNotNull(memory.sessions.snapshot(newSession))
        assertEquals(memory.initial.session.host, newSession.host)
        assertNotEquals(memory.initial.session.generation, newSession.generation)
        response.complete(tokens("account-a-late-refresh"))

        assertNull(refresh.await())
        assertSame(newSnapshot, memory.sessions.snapshot())
        assertSame(newTokens, newSnapshot.tokens)
        assertSame(newTokens, memory.persistedTokens)
        assertNull(memory.sessions.snapshot(memory.initial.session))
        assertEquals(1, memory.persistCalls)
        assertTrue(memory.clearedHosts.isEmpty())
    }

    @Test
    fun unauthorizedOldRefreshCannotClearNewAccount() = runBlocking {
        val memory = MemorySession()
        val response = CompletableDeferred<Unit>()
        val manager = OAuthTokenManager(memory.sessions) {
            response.await()
            throw CnbException.Unauthorized()
        }
        val refresh = async(start = CoroutineStart.UNDISPATCHED) { manager.refresh(memory.initial) }
        assertFalse(refresh.isCompleted)

        val newTokens = tokens("account-b")
        val newSession = requireNotNull(memory.sessions.activate(host, newTokens, memory.sessions.beginLogin()))
        val newSnapshot = requireNotNull(memory.sessions.snapshot(newSession))
        response.complete(Unit)

        assertNull(refresh.await())
        assertSame(newSnapshot, memory.sessions.snapshot())
        assertSame(newTokens, newSnapshot.tokens)
        assertSame(newTokens, memory.persistedTokens)
        assertEquals(1, memory.persistCalls)
        assertTrue(memory.clearedHosts.isEmpty())
    }

    @Test
    fun staleRevisionAndEquivalentSnapshotCannotReplaceOrInvalidateCurrentTokens() {
        val memory = MemorySession()
        val refreshedTokens = tokens("account-a-refreshed")
        val refreshed = requireNotNull(memory.sessions.replaceTokens(memory.initial, refreshedTokens))
        assertSame(memory.initial.session, refreshed.session)
        assertEquals(memory.initial.revision + 1, refreshed.revision)

        assertNull(memory.sessions.replaceTokens(memory.initial, tokens("stale-write")))
        assertFalse(memory.sessions.invalidate(memory.initial))
        // Even identical fields are not the current snapshot reference required by CAS.
        val equivalent = SessionSnapshot(refreshed.session, refreshed.tokens, refreshed.revision)
        assertNull(memory.sessions.replaceTokens(equivalent, tokens("equivalent-write")))
        assertFalse(memory.sessions.invalidate(equivalent))

        assertSame(refreshed, memory.sessions.snapshot())
        assertSame(refreshed, memory.sessions.snapshot(memory.initial.session))
        assertSame(refreshedTokens, memory.persistedTokens)
        assertEquals(1, memory.persistCalls)
        assertTrue(memory.clearedHosts.isEmpty())
    }

    @Test
    fun pendingLoginLeavesOriginalSessionActiveAndRefreshable() = runBlocking {
        val memory = MemorySession()
        memory.sessions.beginLogin()
        assertSame(memory.initial, memory.sessions.snapshot())
        assertSame(memory.initial.tokens, memory.persistedTokens)
        assertEquals(0, memory.persistCalls)

        val refreshedTokens = tokens("account-a-refreshed")
        var refreshCalls = 0
        val manager = OAuthTokenManager(memory.sessions) { stored ->
            refreshCalls++
            assertSame(memory.initial.tokens, stored)
            refreshedTokens
        }
        val refreshed = requireNotNull(manager.refresh(memory.initial))

        assertSame(memory.initial.session, refreshed.session)
        assertSame(refreshed, memory.sessions.snapshot(memory.initial.session))
        assertSame(refreshedTokens, refreshed.tokens)
        assertEquals(memory.initial.revision + 1, refreshed.revision)
        assertSame(refreshedTokens, memory.persistedTokens)
        assertEquals(1, refreshCalls)
        assertEquals(1, memory.persistCalls)
        assertTrue(memory.clearedHosts.isEmpty())
    }

    @Test
    fun signOutRejectsAllExistingLoginAttemptsButAllowsANewAttempt() {
        val memory = MemorySession()
        val firstAttempt = memory.sessions.beginLogin()
        val latestAttempt = memory.sessions.beginLogin()
        assertSame(memory.initial, memory.sessions.signOut())

        assertNull(memory.sessions.activate(host, tokens("cancelled-first"), firstAttempt))
        assertNull(memory.sessions.activate(host, tokens("cancelled-latest"), latestAttempt))
        assertNull(memory.sessions.snapshot())
        assertNull(memory.persistedTokens)
        assertEquals(0, memory.persistCalls)

        val newTokens = tokens("account-b")
        val newSession = requireNotNull(memory.sessions.activate(host, newTokens, memory.sessions.beginLogin()))
        assertSame(newSession, requireNotNull(memory.sessions.snapshot()).session)
        assertSame(newTokens, requireNotNull(memory.sessions.snapshot(newSession)).tokens)
        assertNull(memory.sessions.snapshot(memory.initial.session))
        assertSame(newTokens, memory.persistedTokens)
        assertEquals(1, memory.persistCalls)
        assertEquals(listOf(host.id), memory.clearedHosts)
    }

    @Test
    fun newerLoginSupersedesOldAttemptAndOldSessionCannotReadNewTokens() {
        val memory = MemorySession()
        val oldAttempt = memory.sessions.beginLogin()
        val newAttempt = memory.sessions.beginLogin()
        assertNull(memory.sessions.activate(host, tokens("superseded-login"), oldAttempt))
        assertSame(memory.initial, memory.sessions.snapshot())
        assertEquals(0, memory.persistCalls)

        val newTokens = tokens("account-b")
        val newSession = requireNotNull(memory.sessions.activate(host, newTokens, newAttempt))
        val newSnapshot = requireNotNull(memory.sessions.snapshot(newSession))
        assertEquals(memory.initial.session.host, newSession.host)
        assertNotEquals(memory.initial.session.generation, newSession.generation)
        assertNull(memory.sessions.snapshot(memory.initial.session))
        assertSame(newTokens, newSnapshot.tokens)

        assertNull(memory.sessions.activate(host, tokens("late-old-login"), oldAttempt))
        assertNull(memory.sessions.activate(host, tokens("replayed-login"), newAttempt))
        assertSame(newSnapshot, memory.sessions.snapshot())
        assertSame(newTokens, memory.persistedTokens)
        assertEquals(1, memory.persistCalls)
        assertTrue(memory.clearedHosts.isEmpty())
    }

    @Test
    fun networkFailurePropagatesWithoutChangingSessionOrCredentials() = runBlocking {
        val memory = MemorySession()
        val failure = CnbException.Network(IOException("Test-only network failure"))
        val manager = OAuthTokenManager(memory.sessions) { throw failure }

        assertSame(failure, runCatching { manager.refresh(memory.initial) }.exceptionOrNull())
        assertSame(memory.initial, memory.sessions.snapshot())
        assertSame(memory.initial, memory.sessions.snapshot(memory.initial.session))
        assertSame(memory.initial.tokens, memory.persistedTokens)
        assertEquals(0, memory.persistCalls)
        assertTrue(memory.clearedHosts.isEmpty())
    }

    @Test
    fun unauthorizedCurrentRefreshClearsOnlyCurrentCredentials() = runBlocking {
        val memory = MemorySession()
        val manager = OAuthTokenManager(memory.sessions) { throw CnbException.Unauthorized() }

        assertNull(manager.refresh(memory.initial))
        assertNull(memory.sessions.snapshot())
        assertNull(memory.sessions.snapshot(memory.initial.session))
        assertNull(memory.persistedTokens)
        assertEquals(0, memory.persistCalls)
        assertEquals(listOf(host.id), memory.clearedHosts)
    }

    @Test
    fun refreshKeepsPersistedUsernameForColdStart() = runBlocking {
        val memory = MemorySession()
        assertTrue(memory.sessions.recordUsername(memory.initial.session, "alice"))
        val current = requireNotNull(memory.sessions.snapshot())
        val manager = OAuthTokenManager(memory.sessions) { tokens("account-a-refreshed") }

        val refreshed = requireNotNull(manager.refresh(current))

        assertEquals("alice", refreshed.tokens.username)
        assertEquals("alice", memory.persistedTokens?.username)
        assertEquals("TEST-ONLY-NOT-A-REAL-ACCESS-TOKEN-account-a-refreshed", refreshed.tokens.accessToken)
    }

    @Test
    fun learningUsernameDuringRefreshDoesNotDiscardRefreshedCredentials() = runBlocking {
        val memory = MemorySession()
        val response = CompletableDeferred<StoredTokens>()
        val manager = OAuthTokenManager(memory.sessions) { response.await() }
        val refresh = async(start = CoroutineStart.UNDISPATCHED) { manager.refresh(memory.initial) }
        assertTrue(memory.sessions.recordUsername(memory.initial.session, "alice"))
        response.complete(tokens("account-a-refreshed"))

        val refreshed = requireNotNull(refresh.await())

        assertEquals("alice", refreshed.tokens.username)
        assertEquals("alice", memory.persistedTokens?.username)
        assertEquals("TEST-ONLY-NOT-A-REAL-ACCESS-TOKEN-account-a-refreshed", refreshed.tokens.accessToken)
    }

    @Test
    fun usernameMetadataChangeDoesNotPreventRefreshingFailedToken() = runBlocking {
        val memory = MemorySession()
        assertTrue(memory.sessions.recordUsername(memory.initial.session, "alice"))
        var refreshCalls = 0
        val manager = OAuthTokenManager(memory.sessions) {
            refreshCalls++
            tokens("account-a-refreshed")
        }

        val refreshed = requireNotNull(manager.refresh(memory.initial))

        assertEquals(1, refreshCalls)
        assertEquals("alice", refreshed.tokens.username)
        assertEquals("TEST-ONLY-NOT-A-REAL-ACCESS-TOKEN-account-a-refreshed", refreshed.tokens.accessToken)
    }

    @Test
    fun invalidRefreshStillClearsSessionWhenUsernameWasLearnedInFlight() = runBlocking {
        val memory = MemorySession()
        val response = CompletableDeferred<Unit>()
        val manager = OAuthTokenManager(memory.sessions) {
            response.await()
            throw CnbException.Unauthorized()
        }
        val refresh = async(start = CoroutineStart.UNDISPATCHED) { manager.refresh(memory.initial) }
        assertTrue(memory.sessions.recordUsername(memory.initial.session, "alice"))
        response.complete(Unit)

        assertNull(refresh.await())
        assertNull(memory.sessions.snapshot())
        assertNull(memory.persistedTokens)
    }

    private fun tokens(label: String) = StoredTokens(
        accessToken = "TEST-ONLY-NOT-A-REAL-ACCESS-TOKEN-$label",
        refreshToken = "TEST-ONLY-NOT-A-REAL-REFRESH-TOKEN-$label",
        clientId = "test-only-client-id",
        oauthBaseUrl = host.webBase,
    )

    private inner class MemorySession {
        var persistedTokens: StoredTokens? = tokens("account-a")
        var persistCalls = 0
        val clearedHosts = mutableListOf<String>()
        val sessions = SessionManager(
            initialHost = host,
            initialTokens = persistedTokens,
            persist = { savedHost, stored ->
                assertEquals(host, savedHost)
                persistedTokens = stored
                persistCalls++
            },
            clear = { hostId ->
                clearedHosts.add(hostId)
                persistedTokens = null
            },
        )
        val initial = requireNotNull(sessions.snapshot())
    }
}
