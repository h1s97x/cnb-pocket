package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.BuildConfig
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.oauth.OAUTH_REDIRECT_URI
import dev.h1s97x.cnbpocket.core.oauth.OAuthClient
import dev.h1s97x.cnbpocket.core.oauth.OAuthCallbackException
import dev.h1s97x.cnbpocket.core.oauth.OAuthCallbackParser
import dev.h1s97x.cnbpocket.core.oauth.toStoredTokens
import dev.h1s97x.cnbpocket.core.session.ClientInvalidator
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.session.SessionScope
import dev.h1s97x.cnbpocket.core.store.PendingOAuth
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.core.model.TokenInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class AuthRepository(
    private val settings: SettingsStore,
    private val tokens: SecureTokenStore,
    private val sessions: SessionManager,
    private val clients: CnbClientFactory,
    private val oauth: OAuthClient,
    private val clearAccountData: suspend (hostId: String, username: String?) -> Unit = { _, _ -> },
) {
    private var scope: SessionScope = SessionScope(
        sessions = sessions,
        clients = object : ClientInvalidator {
            override fun invalidateClients() = clients.invalidate()
        },
        clearAccountData = { hostId, username -> runCatching { clearAccountData(hostId, username) } },
    )

    constructor(
        settings: SettingsStore,
        tokens: SecureTokenStore,
        scope: SessionScope,
        clients: CnbClientFactory,
        oauth: OAuthClient,
    ) : this(settings, tokens, scope.sessions, clients, oauth) {
        this.scope = scope
    }

    val host: CnbHost get() = sessions.current()?.host ?: settings.host()

    fun hasToken(): Boolean = sessions.current() != null

    fun username(): String? = sessions.snapshot()?.tokens?.username

    fun tokenTail(): String? = sessions.snapshot()?.tokens?.accessToken?.takeLast(4)

    fun usesOAuth(): Boolean = sessions.snapshot()?.tokens?.isOAuth == true

    fun oauthClientId(host: CnbHost = this.host): String? =
        settings.oauthClientId(host.id) ?: BuildConfig.CNB_OAUTH_CLIENT_ID
            .takeIf { host == CnbHost.CNB_COOL && it.isNotBlank() }

    fun authorizationUri(host: CnbHost, clientId: String): Result<String> = runCatching {
        validateHost(host)
        require(clientId.isNotBlank()) { "CNB 暂未开放第三方 OAuth 应用登记，请使用访问令牌登录，或继续免登录浏览。" }
        val normalizedClientId = clientId.trim()
        val state = oauth.newState()
        val codeVerifier = oauth.newCodeVerifier()
        val nonce = oauth.newNonce()
        tokens.savePendingOAuth(
            PendingOAuth(
                state = state,
                clientId = normalizedClientId,
                apiBase = host.apiBase,
                webBase = host.webBase,
                redirectUri = OAUTH_REDIRECT_URI,
                createdAt = System.currentTimeMillis() / 1000,
                codeVerifier = codeVerifier,
                nonce = nonce,
            ),
        )
        oauth.authorizationUrl(
            webBase = host.webBase,
            clientId = normalizedClientId,
            state = state,
            redirectUri = OAUTH_REDIRECT_URI,
            codeChallenge = oauth.codeChallenge(codeVerifier),
            nonce = nonce,
        )
    }

    suspend fun completeOAuth(callback: String): Result<CnbUser> {
        val pending = tokens.pendingOAuth()
            ?: return Result.failure(CnbException.InvalidInput("没有待完成的授权，请重新发起登录。"))
        if (System.currentTimeMillis() / 1000 - pending.createdAt > 600) {
            tokens.clearPendingOAuth()
            return Result.failure(CnbException.InvalidInput("授权已超时，请重新授权。"))
        }
        val parsed = OAuthCallbackParser.parse(callback, pending.state).getOrElse { error ->
            if ((error as? OAuthCallbackException)?.consumePending != false) tokens.clearPendingOAuth()
            return Result.failure(CnbException.InvalidInput(error.message ?: "授权回调无效"))
        }
        // 授权码单次有效：state 校验后立即消费待授权记录，防止回调重放。
        tokens.clearPendingOAuth()
        val host = runCatching { CnbHost.custom(pending.apiBase, pending.webBase) }
            .getOrElse {
                return Result.failure(CnbException.InvalidInput("授权实例地址无效，请重新授权。"))
            }
        val codeVerifier = pending.codeVerifier?.takeIf { it.isNotBlank() }
        val nonce = pending.nonce?.takeIf { it.isNotBlank() }
        if (codeVerifier == null || nonce == null) {
            return Result.failure(CnbException.InvalidInput("授权信息已过期，请重新发起登录。"))
        }
        val attempt = sessions.beginLogin()
        val exchanged = try {
            oauth.exchange(
                webBase = host.webBase,
                clientId = pending.clientId,
                code = parsed.code,
                redirectUri = pending.redirectUri,
                codeVerifier = codeVerifier,
                nonce = nonce,
            ).toStoredTokens(
                clientId = pending.clientId,
                oauthBaseUrl = host.webBase,
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return Result.failure(
                when (error) {
                    is CnbException.Unauthorized -> CnbException.InvalidInput("授权码已失效或已被使用，请重新授权。")
                    is CnbException -> error
                    else -> CnbException.InvalidInput(error.message ?: "授权失败")
                },
            )
        }
        return validateLogin(host, exchanged, attempt).onSuccess {
            settings.saveOAuthClientId(host.id, pending.clientId)
        }
    }

    suspend fun signIn(host: CnbHost, token: String): Result<CnbUser> {
        val normalizedToken = token.trim()
        if (!host.apiBase.startsWith("https://")) {
            return Result.failure(CnbException.InvalidInput("接口地址要以 https:// 开头"))
        }
        val attempt = sessions.beginLogin()
        tokens.clearPendingOAuth()
        return validateLogin(host, StoredTokens(normalizedToken), attempt)
    }

    suspend fun currentUser(): Result<CnbUser> {
        val session = sessions.current() ?: return Result.failure(CnbException.Unauthorized())
        return try {
            val user = cnbCall { clients.api(session).currentUser() }
            currentCoroutineContext().ensureActive()
            if (!sessions.recordUsername(session, user.username)) {
                throw CancellationException("账号请求所属会话已失效。")
            }
            Result.success(user)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }

    suspend fun tokenInfo(): TokenInfo? {
        val session = sessions.current() ?: return null
        return try {
            cnbCall { clients.api(session).tokenInfo() }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signOut() {
        val ended = withContext(NonCancellable) { scope.signOut() }
        tokens.clearPendingOAuth()
        val stored = ended?.tokens
        if (stored != null && stored.isOAuth) {
            val webBase = stored.oauthBaseUrl.orEmpty()
            val clientId = stored.clientId.orEmpty()
            withContext(NonCancellable) {
                listOfNotNull(stored.refreshToken, stored.accessToken).forEach { token ->
                    runCatching { oauth.revoke(webBase, clientId, token) }
                }
            }
        }
    }

    private suspend fun validateLogin(
        host: CnbHost,
        candidate: StoredTokens,
        attempt: Long,
    ): Result<CnbUser> = try {
        val user = cnbCall { clients.validateCredentials(host, candidate.accessToken) }
        currentCoroutineContext().ensureActive()
        scope.activate(host, candidate.copy(username = user.username), attempt)
            ?: throw CancellationException("登录请求已被替换或取消。")
        Result.success(user)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    private fun validateHost(host: CnbHost) {
        require(host.apiBase.startsWith("https://")) { "接口地址要以 https:// 开头" }
        require(host.webBase.startsWith("https://")) { "站点地址要以 https:// 开头" }
    }
}
