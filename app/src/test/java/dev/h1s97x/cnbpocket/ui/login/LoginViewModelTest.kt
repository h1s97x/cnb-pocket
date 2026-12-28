package dev.h1s97x.cnbpocket.ui.login

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val auth = mock(AuthRepository::class.java)
    private val host = CnbHost.CNB_COOL
    private val token = "test-only-token-for-login"
    private val user = CnbUser("alice")

    @Before
    fun setUp(): Unit = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        `when`(auth.host).thenReturn(host)
        `when`(auth.oauthClientId(host)).thenReturn(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun defaultInstanceInitializesFromRepositoryHost(): Unit = runTest {
        val model = LoginViewModel(auth)

        assertEquals(host.apiBase, model.state.value.apiBase)
        assertEquals(host.webBase, model.state.value.webBase)
        assertEquals("", model.state.value.oauthClientId)
        assertEquals("", model.state.value.token)
        assertFalse(model.state.value.busy)
        assertNull(model.state.value.error)
        verify(auth).oauthClientId(host)
    }

    @Test
    fun customInstanceInitializesHostAndPreconfiguredOAuthClientId(): Unit = runTest {
        val customHost = CnbHost.custom(
            "https://api.enterprise.example.test/cnb/",
            "https://enterprise.example.test/cnb",
        )
        `when`(auth.host).thenReturn(customHost)
        `when`(auth.oauthClientId(customHost)).thenReturn("test-only-enterprise-client")
        val model = LoginViewModel(auth)

        assertEquals(customHost.apiBase, model.state.value.apiBase)
        assertEquals(customHost.webBase, model.state.value.webBase)
        assertEquals("test-only-enterprise-client", model.state.value.oauthClientId)
        assertTrue(model.state.value.canSubmitOAuth)
        assertFalse(model.state.value.busy)
        assertNull(model.state.value.error)
        verify(auth).oauthClientId(customHost)
    }

    @Test
    fun oauthSubmissionRequiresConfiguredClientIdAndIdleState(): Unit = runTest {
        val unconfigured = LoginViewModel(auth)
        assertFalse(unconfigured.state.value.canSubmitOAuth)

        `when`(auth.oauthClientId(host)).thenReturn("   ")
        val blankConfiguration = LoginViewModel(auth)
        assertFalse(blankConfiguration.state.value.canSubmitOAuth)

        `when`(auth.oauthClientId(host)).thenReturn("test-only-client")
        `when`(auth.signIn(host, token)).thenReturn(Result.success(user))
        val configured = LoginViewModel(auth)
        assertTrue(configured.state.value.canSubmitOAuth)

        configured.onTokenChange(token)
        configured.submit()
        assertTrue(configured.state.value.busy)
        assertFalse(configured.state.value.canSubmitOAuth)
        advanceUntilIdle()

        assertFalse(configured.state.value.busy)
        assertTrue(configured.state.value.canSubmitOAuth)
        assertNull(configured.state.value.error)
    }

    @Test
    fun blankOrShortTokenSubmissionShowsActionableErrorWithoutSigningIn(): Unit = runTest {
        val model = LoginViewModel(auth)
        val invalidTokens = listOf("", "   ", "short", "  short  ", "1234567890123456789")

        for (invalidToken in invalidTokens) {
            model.onTokenChange(invalidToken)
            assertNull(model.state.value.error)
            model.submit()
            advanceUntilIdle()

            val error = model.state.value.error
            assertTrue(error is CnbException.InvalidInput)
            assertTrue(error?.message.orEmpty().contains("访问令牌"))
            assertTrue(error?.message.orEmpty().contains("至少 20 位"))
            assertFalse(model.state.value.busy)
            verify(auth, never()).signIn(host, invalidToken.trim())
        }
    }

    @Test
    fun validTokenIsTrimmedBeforeSignInAndCompletionClearsBusy(): Unit = runTest {
        `when`(auth.signIn(host, token)).thenReturn(Result.success(user))
        val model = LoginViewModel(auth)
        val pastedToken = " \n\t$token\t\n "
        model.onTokenChange(pastedToken)

        model.submit()
        assertTrue(model.state.value.busy)
        assertNull(model.state.value.error)
        model.submit()
        advanceUntilIdle()

        assertFalse(model.state.value.busy)
        assertNull(model.state.value.error)
        verify(auth, times(1)).signIn(host, token)
        verify(auth, never()).signIn(host, pastedToken)
    }

    @Test
    fun failedSignInClearsBusyAndAllowsRetryWithAnExplicitError(): Unit = runTest {
        val error = CnbException.Unauthorized()
        `when`(auth.signIn(host, token)).thenReturn(Result.failure(error), Result.success(user))
        val model = LoginViewModel(auth)
        model.onTokenChange(token)

        model.submit()
        assertTrue(model.state.value.busy)
        advanceUntilIdle()

        assertFalse(model.state.value.busy)
        assertSame(error, model.state.value.error)
        assertTrue(model.state.value.error?.message.orEmpty().contains("重新登录"))
        assertEquals(token, model.state.value.token)

        model.submit()
        assertTrue(model.state.value.busy)
        assertNull(model.state.value.error)
        advanceUntilIdle()

        assertFalse(model.state.value.busy)
        assertNull(model.state.value.error)
        verify(auth, times(2)).signIn(host, token)
    }

    @Test
    fun configuredOAuthReturnsAuthorizationUrlWithoutClientIdInput(): Unit = runTest {
        val clientId = "test-only-client"
        val authorizationUrl = "https://cnb.example.test/oauth/authorize?state=test-only-state"
        `when`(auth.oauthClientId(host)).thenReturn(clientId)
        // 非 suspend 的 Result<String> 成功返回值在 JVM 中是未装箱的 String。
        `when`(auth.authorizationUri(host, clientId)).thenAnswer { authorizationUrl }
        val model = LoginViewModel(auth)
        val receivedUrls = mutableListOf<String>()

        assertEquals(clientId, model.state.value.oauthClientId)
        assertTrue(model.state.value.canSubmitOAuth)
        model.startOAuth { receivedUrls.add(it) }
        advanceUntilIdle()

        assertEquals(listOf(authorizationUrl), receivedUrls)
        assertFalse(model.state.value.busy)
        assertNull(model.state.value.error)
        verify(auth, times(1)).authorizationUri(host, clientId)
        verify(auth, never()).signIn(host, "")
    }

    @Test
    fun oauthMarksWaitingForBrowserUntilReturnedOrCancelled(): Unit = runTest {
        val clientId = "test-only-client"
        val authorizationUrl = "https://cnb.example.test/oauth/authorize?state=test-only-state"
        `when`(auth.oauthClientId(host)).thenReturn(clientId)
        `when`(auth.authorizationUri(host, clientId)).thenAnswer { authorizationUrl }
        val model = LoginViewModel(auth)

        model.startOAuth { }
        assertTrue(model.state.value.awaitingAuthorization)
        assertFalse(model.state.value.authorizationReturned)
        assertNull(model.state.value.error)

        model.onReturnedToApp()
        assertTrue(model.state.value.authorizationReturned)

        model.cancelAuthorization()
        assertFalse(model.state.value.awaitingAuthorization)
        assertFalse(model.state.value.authorizationReturned)
    }

    @Test
    fun oauthBrowserOpenFailureShowsActionableErrorAndLeavesWaiting(): Unit = runTest {
        val clientId = "test-only-client"
        `when`(auth.oauthClientId(host)).thenReturn(clientId)
        `when`(auth.authorizationUri(host, clientId)).thenAnswer { "https://cnb.example.test/oauth/authorize" }
        val model = LoginViewModel(auth)

        model.startOAuth { throw IllegalStateException("test-only-no-browser") }

        assertFalse(model.state.value.awaitingAuthorization)
        assertFalse(model.state.value.authorizationReturned)
        val error = model.state.value.error
        assertTrue(error is CnbException.InvalidInput)
        assertTrue(error?.message.orEmpty().contains("无法打开浏览器"))
    }

    @Test
    fun oauthStartFailureSurfacesErrorWithoutWaiting(): Unit = runTest {
        val clientId = "test-only-client"
        val failure = CnbException.InvalidInput("授权实例地址无效")
        `when`(auth.oauthClientId(host)).thenReturn(clientId)
        `when`(auth.authorizationUri(host, clientId)).thenReturn(Result.failure(failure))
        val model = LoginViewModel(auth)

        model.startOAuth { }

        assertFalse(model.state.value.awaitingAuthorization)
        assertSame(failure, model.state.value.error)
    }

    @Test
    fun completeOAuthFailureClearsCompletingAndShowsError(): Unit = runTest {
        val callback = "cnbpocket://oauth/callback?code=abc&state=state-1"
        val failure = CnbException.InvalidInput("授权码已失效或已被使用，请重新授权。")
        `when`(auth.completeOAuth(callback)).thenReturn(Result.failure(failure))
        val model = LoginViewModel(auth)
        model.completeOAuth(callback)

        assertTrue(model.state.value.busy)
        assertTrue(model.state.value.completingOAuth)
        assertFalse(model.state.value.awaitingAuthorization)
        assertNull(model.state.value.error)
        advanceUntilIdle()

        assertFalse(model.state.value.busy)
        assertFalse(model.state.value.completingOAuth)
        assertSame(failure, model.state.value.error)
    }

    @Test
    fun completeOAuthSuccessClearsCompletingAndWaiting(): Unit = runTest {
        val callback = "cnbpocket://oauth/callback?code=abc&state=state-1"
        `when`(auth.completeOAuth(callback)).thenReturn(Result.success(user))
        val model = LoginViewModel(auth)
        model.completeOAuth(callback)
        assertTrue(model.state.value.completingOAuth)
        advanceUntilIdle()

        assertFalse(model.state.value.busy)
        assertFalse(model.state.value.completingOAuth)
        assertFalse(model.state.value.awaitingAuthorization)
        assertNull(model.state.value.error)
    }
}
