package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.core.net.CnbApi
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.oauth.OAUTH_REDIRECT_URI
import dev.h1s97x.cnbpocket.core.oauth.OAUTH_SCOPES
import dev.h1s97x.cnbpocket.core.oauth.OAuthClient
import dev.h1s97x.cnbpocket.core.oauth.OAuthTokenResponse
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.store.PendingOAuth
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import dev.h1s97x.cnbpocket.core.model.CnbUser
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`

class AuthRepositoryTest {
    private val host = CnbHost.CNB_COOL
    private val clients = mock(CnbClientFactory::class.java)
    private val api = mock(CnbApi::class.java)
    private var encodedTokens: String? = null

    private fun newSessions(initial: StoredTokens? = null) = SessionManager(
        initialHost = host,
        initialTokens = initial,
        persist = { _, stored -> encodedTokens = CnbJson.encodeToString(stored) },
        clear = { encodedTokens = null },
    )

    private fun createAuth(sessions: SessionManager) = AuthRepository(
        mock(SettingsStore::class.java),
        mock(SecureTokenStore::class.java),
        sessions,
        clients,
        mock(OAuthClient::class.java),
    )

    @Test
    fun loginPersistsUsernameAndColdStartNeedsNoRequest() = runBlocking {
        val sessions = newSessions()
        val auth = createAuth(sessions)
        `when`(clients.validateCredentials(host, "test-only-token")).thenReturn(CnbUser("alice"))

        assertEquals("alice", auth.signIn(host, "test-only-token").getOrThrow().username)
        assertEquals("alice", sessions.snapshot()?.tokens?.username)
        val restored = newSessions(CnbJson.decodeFromString<StoredTokens>(requireNotNull(encodedTokens)))
        val restoredClients = mock(CnbClientFactory::class.java)
        val restoredAuth = AuthRepository(
            mock(SettingsStore::class.java), mock(SecureTokenStore::class.java),
            restored, restoredClients, mock(OAuthClient::class.java),
        )

        assertTrue(restoredAuth.hasToken())
        assertEquals("alice", restoredAuth.username())
        verifyNoInteractions(restoredClients)
    }

    @Test
    fun legacySessionLearnsUsernameAndRestoresItOnNextColdStart() = runBlocking {
        val sessions = newSessions(StoredTokens("test-only-token"))
        val auth = createAuth(sessions)
        `when`(clients.api(requireNotNull(sessions.current()))).thenReturn(api)
        `when`(api.currentUser()).thenReturn(CnbUser("alice"))
        assertNull(auth.username())

        assertEquals("alice", auth.currentUser().getOrThrow().username)
        assertEquals("alice", auth.username())
        assertEquals("alice", sessions.snapshotState.value?.tokens?.username)
        assertEquals(sessions.current(), sessions.snapshotState.value?.session)
        val restored = newSessions(CnbJson.decodeFromString<StoredTokens>(requireNotNull(encodedTokens)))
        assertEquals("alice", createAuth(restored).username())
    }

    @Test
    fun accountRequestFailureDoesNotEraseKnownUsername() = runBlocking {
        val stored = StoredTokens("test-only-token", username = "alice")
        val sessions = newSessions(stored)
        val auth = createAuth(sessions)
        `when`(clients.api(requireNotNull(sessions.current()))).thenReturn(api)
        `when`(api.currentUser()).thenAnswer { throw IOException("test-only-offline") }

        assertTrue(auth.currentUser().exceptionOrNull() is CnbException.Network)
        assertEquals("alice", auth.username())
        assertSame(stored, sessions.snapshot()?.tokens)
    }

    @Test
    fun signOutClearsUsernameAndAnotherLoginOnSameHostDoesNotReuseIt() = runBlocking {
        val sessions = newSessions(StoredTokens("test-only-token-a", username = "alice"))
        val auth = createAuth(sessions)
        auth.signOut()

        assertNull(auth.username())
        assertNull(sessions.snapshotState.value)
        assertFalse(auth.hasToken())
        assertNull(encodedTokens)
        `when`(clients.validateCredentials(host, "test-only-token-b")).thenReturn(CnbUser("bob"))
        auth.signIn(host, "test-only-token-b").getOrThrow()
        assertEquals("bob", auth.username())
        assertEquals("bob", CnbJson.decodeFromString<StoredTokens>(requireNotNull(encodedTokens)).username)
    }

    @Test
    fun lateAccountResponseCannotOverwriteAnotherAccountOnSameHost() = runBlocking {
        val sessions = newSessions(StoredTokens("test-only-token-a", username = "alice"))
        val auth = createAuth(sessions)
        val started = CompletableDeferred<Unit>()
        val response = CompletableDeferred<CnbUser>()
        `when`(clients.api(requireNotNull(sessions.current()))).thenReturn(api)
        `when`(api.currentUser()).thenAnswer {
            started.complete(Unit)
            runBlocking { response.await() }
        }
        val request = async { auth.currentUser() }
        started.await()
        sessions.activate(host, StoredTokens("test-only-token-b", username = "bob"), sessions.beginLogin())
        response.complete(CnbUser("alice"))

        assertTrue(runCatching { request.await() }.exceptionOrNull() is CancellationException)
        assertEquals("bob", auth.username())
        assertEquals("bob", CnbJson.decodeFromString<StoredTokens>(requireNotNull(encodedTokens)).username)
    }

    @Test
    fun lateAccountResponseCannotRestoreIdentityAfterSignOut() = runBlocking {
        val sessions = newSessions(StoredTokens("test-only-token", username = "alice"))
        val auth = createAuth(sessions)
        val started = CompletableDeferred<Unit>()
        val response = CompletableDeferred<CnbUser>()
        `when`(clients.api(requireNotNull(sessions.current()))).thenReturn(api)
        `when`(api.currentUser()).thenAnswer {
            started.complete(Unit)
            runBlocking { response.await() }
        }
        val request = async { auth.currentUser() }
        started.await()
        auth.signOut()
        response.complete(CnbUser("alice"))

        assertTrue(runCatching { request.await() }.exceptionOrNull() is CancellationException)
        assertNull(auth.username())
        assertNull(encodedTokens)
    }

    private fun pendingOAuth(createdAt: Long = System.currentTimeMillis() / 1000) = PendingOAuth(
        state = "state-1",
        clientId = "client-1",
        apiBase = host.apiBase,
        webBase = host.webBase,
        redirectUri = OAUTH_REDIRECT_URI,
        createdAt = createdAt,
        codeVerifier = "verifier-1",
        nonce = "nonce-1",
    )

    @Test
    fun authorizationUriStoresPkceVerifierAndNonce() = runBlocking {
        val saved = mutableListOf<PendingOAuth>()
        val store = mock(SecureTokenStore::class.java) { invocation ->
            if (invocation.method.name == "savePendingOAuth") {
                saved.add(invocation.getArgument(0))
            }
            null
        }
        val oauth = OAuthClient()
        val auth = AuthRepository(mock(SettingsStore::class.java), store, newSessions(), clients, oauth)

        val url = auth.authorizationUri(host, " client-1 ").getOrThrow().toHttpUrl()

        assertEquals("cnb.cool", url.host)
        assertEquals("/oauth2/auth", url.encodedPath)
        assertEquals("client-1", url.queryParameter("client_id"))
        assertEquals(OAUTH_REDIRECT_URI, url.queryParameter("redirect_uri"))
        assertEquals(OAUTH_SCOPES, url.queryParameter("scope"))
        assertEquals("S256", url.queryParameter("code_challenge_method"))
        val pending = saved.single()
        assertEquals("client-1", pending.clientId)
        val verifier = requireNotNull(pending.codeVerifier)
        assertTrue(verifier.length in 43..128)
        assertEquals(oauth.codeChallenge(verifier), url.queryParameter("code_challenge"))
        assertEquals(pending.nonce, url.queryParameter("nonce"))
        assertEquals(OAUTH_REDIRECT_URI, pending.redirectUri)
    }

    @Test
    fun completeOAuthConsumesPendingOnceAndRejectsReplay(): Unit = runBlocking {
        val store = mock(SecureTokenStore::class.java)
        val settings = mock(SettingsStore::class.java)
        val oauth = mock(OAuthClient::class.java)
        val sessions = newSessions()
        val auth = AuthRepository(settings, store, sessions, clients, oauth)
        `when`(store.pendingOAuth()).thenReturn(pendingOAuth(), null)
        `when`(
            oauth.exchange(
                host.webBase,
                "client-1",
                "abc+123",
                OAUTH_REDIRECT_URI,
                "verifier-1",
                "nonce-1",
            ),
        ).thenReturn(
            OAuthTokenResponse("access-1", refreshToken = "refresh-1", expiresIn = 3600),
        )
        `when`(clients.validateCredentials(host, "access-1")).thenReturn(CnbUser("alice"))
        val callback = "cnbpocket://oauth/callback?code=abc%2B123&state=state-1"

        assertEquals("alice", auth.completeOAuth(callback).getOrThrow().username)
        verify(store, times(1)).clearPendingOAuth()
        verify(settings).saveOAuthClientId(host.id, "client-1")
        assertTrue(auth.usesOAuth())

        val replay = auth.completeOAuth(callback).exceptionOrNull()
        assertTrue(replay is CnbException.InvalidInput)
        verify(oauth, times(1)).exchange(
            host.webBase,
            "client-1",
            "abc+123",
            OAUTH_REDIRECT_URI,
            "verifier-1",
            "nonce-1",
        )
    }

    @Test
    fun mismatchedOAuthStateKeepsPendingAuthorization() = runBlocking {
        val store = mock(SecureTokenStore::class.java)
        val oauth = mock(OAuthClient::class.java)
        val auth = AuthRepository(mock(SettingsStore::class.java), store, newSessions(), clients, oauth)
        `when`(store.pendingOAuth()).thenReturn(pendingOAuth())

        val error = auth.completeOAuth("cnbpocket://oauth/callback?code=abc&state=attacker").exceptionOrNull()

        assertTrue(error is CnbException.InvalidInput)
        verify(store, never()).clearPendingOAuth()
        verifyNoInteractions(oauth)
    }

    @Test
    fun deniedOAuthCallbackConsumesPendingWithCancellationMessage() = runBlocking {
        val store = mock(SecureTokenStore::class.java)
        val oauth = mock(OAuthClient::class.java)
        val auth = AuthRepository(mock(SettingsStore::class.java), store, newSessions(), clients, oauth)
        `when`(store.pendingOAuth()).thenReturn(pendingOAuth())

        val error = auth.completeOAuth(
            "cnbpocket://oauth/callback?error=access_denied&state=state-1",
        ).exceptionOrNull()

        assertTrue(error?.message.orEmpty().contains("取消"))
        verify(store, times(1)).clearPendingOAuth()
        verifyNoInteractions(oauth)
    }

    @Test
    fun expiredPendingOAuthIsClearedBeforeExchange() = runBlocking {
        val store = mock(SecureTokenStore::class.java)
        val oauth = mock(OAuthClient::class.java)
        val auth = AuthRepository(mock(SettingsStore::class.java), store, newSessions(), clients, oauth)
        `when`(store.pendingOAuth()).thenReturn(pendingOAuth(System.currentTimeMillis() / 1000 - 601))

        val error = auth.completeOAuth(
            "cnbpocket://oauth/callback?code=abc&state=state-1",
        ).exceptionOrNull()

        assertTrue(error is CnbException.InvalidInput)
        assertTrue(error?.message.orEmpty().contains("超时"))
        verify(store, times(1)).clearPendingOAuth()
        verifyNoInteractions(oauth)
    }

    @Test
    fun legacyPendingWithoutPkceAndNonceIsConsumedAndRejected() = runBlocking {
        val store = mock(SecureTokenStore::class.java)
        val oauth = mock(OAuthClient::class.java)
        val auth = AuthRepository(mock(SettingsStore::class.java), store, newSessions(), clients, oauth)
        `when`(store.pendingOAuth()).thenReturn(pendingOAuth().copy(codeVerifier = null, nonce = null))

        val error = auth.completeOAuth("cnbpocket://oauth/callback?code=abc&state=state-1").exceptionOrNull()

        assertTrue(error is CnbException.InvalidInput)
        assertTrue(error?.message.orEmpty().contains("重新发起登录"))
        verify(store, times(1)).clearPendingOAuth()
        verifyNoInteractions(oauth)
    }

    @Test
    fun usedAuthorizationCodeMapsToActionableInvalidCodeMessage() = runBlocking {
        val store = mock(SecureTokenStore::class.java)
        val oauth = mock(OAuthClient::class.java)
        val auth = AuthRepository(mock(SettingsStore::class.java), store, newSessions(), clients, oauth)
        `when`(store.pendingOAuth()).thenReturn(pendingOAuth())
        `when`(
            oauth.exchange(
                host.webBase,
                "client-1",
                "abc",
                OAUTH_REDIRECT_URI,
                "verifier-1",
                "nonce-1",
            ),
        ).thenAnswer { throw CnbException.Unauthorized() }

        val error = auth.completeOAuth("cnbpocket://oauth/callback?code=abc&state=state-1").exceptionOrNull()

        assertTrue(error is CnbException.InvalidInput)
        assertTrue(error?.message.orEmpty().contains("授权码已失效"))
        verify(store, times(1)).clearPendingOAuth()
    }

    @Test
    fun idTokenValidationFailureIsSurfacedAndDoesNotActivateSession() = runBlocking {
        val store = mock(SecureTokenStore::class.java)
        val oauth = mock(OAuthClient::class.java)
        val sessions = newSessions()
        val auth = AuthRepository(mock(SettingsStore::class.java), store, sessions, clients, oauth)
        `when`(store.pendingOAuth()).thenReturn(pendingOAuth())
        `when`(
            oauth.exchange(
                host.webBase,
                "client-1",
                "abc",
                OAUTH_REDIRECT_URI,
                "verifier-1",
                "nonce-1",
            ),
        ).thenAnswer { throw CnbException.InvalidInput("身份令牌签名校验失败，请重新授权。") }

        val error = auth.completeOAuth("cnbpocket://oauth/callback?code=abc&state=state-1").exceptionOrNull()

        assertTrue(error is CnbException.InvalidInput)
        assertTrue(error?.message.orEmpty().contains("身份令牌"))
        assertNull(sessions.snapshotState.value)
        verifyNoInteractions(clients)
    }

    @Test
    fun signOutClearsAccountDataAndRevokesOAuthTokens() = runBlocking {
        val cleared = mutableListOf<Pair<String, String?>>()
        val store = mock(SecureTokenStore::class.java)
        val oauth = mock(OAuthClient::class.java)
        val sessions = newSessions(
            StoredTokens(
                "access-1",
                refreshToken = "refresh-1",
                clientId = "client-1",
                oauthBaseUrl = host.webBase,
                username = "alice",
            ),
        )
        val auth = AuthRepository(mock(SettingsStore::class.java), store, sessions, clients, oauth) { hostId, username ->
            cleared.add(hostId to username)
        }

        auth.signOut()

        assertEquals(listOf(host.id to "alice"), cleared)
        verify(store, times(1)).clearPendingOAuth()
        verify(clients, times(1)).invalidate()
        verify(oauth).revoke(host.webBase, "client-1", "refresh-1")
        verify(oauth).revoke(host.webBase, "client-1", "access-1")
        assertNull(sessions.snapshotState.value)
    }
}
