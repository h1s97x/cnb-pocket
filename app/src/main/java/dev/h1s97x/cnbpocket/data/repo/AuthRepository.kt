package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.oauth.OAUTH_REDIRECT_URI
import dev.h1s97x.cnbpocket.core.oauth.OAuthClient
import dev.h1s97x.cnbpocket.core.oauth.OAuthCallbackParser
import dev.h1s97x.cnbpocket.core.oauth.toStoredTokens
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.store.PendingOAuth
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import dev.h1s97x.cnbpocket.data.model.CnbUser
import dev.h1s97x.cnbpocket.data.model.TokenInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class AuthRepository(
    private val settings: SettingsStore,
    private val tokens: SecureTokenStore,
    private val sessions: SessionManager,
    private val clients: CnbClientFactory,
    private val oauth: OAuthClient,
) {

    val host: CnbHost get() = sessions.current()?.host ?: settings.host()

    fun hasToken(): Boolean = sessions.current() != null

    fun tokenTail(): String? = sessions.current()?.let { tokens.token(it.host.id) }?.takeLast(4)

    fun usesOAuth(): Boolean = sessions.current()?.let { tokens.session(it.host.id)?.isOAuth } == true

    fun oauthClientId(host: CnbHost = this.host): String? = settings.oauthClientId(host.id)

    fun authorizationUri(host: CnbHost, clientId: String): Result<String> = runCatching {
        validateHost(host)
        require(clientId.isNotBlank()) { "先填入 CNB OAuth 应用的 Client ID" }
        val state = oauth.newState()
        tokens.savePendingOAuth(
            PendingOAuth(
                state = state,
                clientId = clientId.trim(),
                apiBase = host.apiBase,
                webBase = host.webBase,
                redirectUri = OAUTH_REDIRECT_URI,
                createdAt = System.currentTimeMillis() / 1000,
            ),
        )
        oauth.authorizationUrl(host.webBase, clientId.trim(), state)
    }

    suspend fun completeOAuth(callback: String): Result<CnbUser> {
        val pending = tokens.pendingOAuth()
            ?: return Result.failure(CnbException.InvalidInput("没有待完成的授权，请重新发起登录。"))
        if (System.currentTimeMillis() / 1000 - pending.createdAt > 600) {
            tokens.clearPendingOAuth()
            return Result.failure(CnbException.InvalidInput("授权已超时，请重新登录。"))
        }
        val parsed = OAuthCallbackParser.parse(callback, pending.state).getOrElse { error ->
            return Result.failure(CnbException.InvalidInput(error.message ?: "授权回调无效"))
        }
        val host = runCatching { CnbHost.custom(pending.apiBase, pending.webBase) }
            .getOrElse {
                tokens.clearPendingOAuth()
                return Result.failure(CnbException.InvalidInput("授权实例地址无效，请重新登录。"))
            }
        val previous = tokens.session(host.id)
        val exchanged = try {
            oauth.exchange(host.webBase, pending.clientId, parsed.code).toStoredTokens(
                clientId = pending.clientId,
                oauthBaseUrl = host.webBase,
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return Result.failure(error as? CnbException ?: CnbException.InvalidInput(error.message ?: "授权失败"))
        }
        tokens.saveTokens(host.id, exchanged)
        tokens.clearPendingOAuth()
        clients.invalidate()
        return validateLogin(host, previous, oauthClientId = pending.clientId)
    }

    suspend fun signIn(host: CnbHost, token: String): Result<CnbUser> {
        val normalizedToken = token.trim()
        if (!host.apiBase.startsWith("https://")) {
            return Result.failure(CnbException.InvalidInput("接口地址要以 https:// 开头"))
        }
        val previousHost = settings.host()
        val previous = tokens.session(host.id)
        tokens.clearPendingOAuth()
        settings.saveHost(host)
        tokens.save(host.id, normalizedToken)
        clients.invalidate()
        return validateLogin(host, previous, previousHost)
    }

    suspend fun currentUser(): Result<CnbUser> {
        val session = sessions.current() ?: return Result.failure(CnbException.Unauthorized())
        return try {
            Result.success(cnbCall { clients.api(session.host, session).currentUser() })
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }

    suspend fun tokenInfo(): TokenInfo? {
        val session = sessions.current() ?: return null
        return try {
            cnbCall { clients.api(session.host, session).tokenInfo() }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signOut() {
        val session = sessions.current()
        val stored = session?.let { tokens.session(it.host.id) }
        if (session != null) {
            sessions.invalidate(session.host.id, session.generation)
            tokens.clear(session.host.id)
        }
        tokens.clearPendingOAuth()
        clients.invalidate()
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
        previous: StoredTokens?,
        previousHost: CnbHost = settings.host(),
        oauthClientId: String? = null,
    ): Result<CnbUser> = try {
        Result.success(cnbCall { clients.api(host).currentUser() })
    } catch (error: CancellationException) {
        restoreLogin(host, previous, previousHost)
        throw error
    } catch (error: Throwable) {
        restoreLogin(host, previous, previousHost)
        Result.failure(error)
    }.onSuccess {
        oauthClientId?.let { settings.saveOAuthClientId(host.id, it) }
        sessions.activate(host)
        clients.invalidate()
    }

    private fun restoreLogin(host: CnbHost, previous: StoredTokens?, previousHost: CnbHost) {
        settings.saveHost(previousHost)
        if (previous == null) tokens.clear(host.id) else tokens.saveTokens(host.id, previous)
        clients.invalidate()
    }

    private fun validateHost(host: CnbHost) {
        require(host.apiBase.startsWith("https://")) { "接口地址要以 https:// 开头" }
        require(host.webBase.startsWith("https://")) { "站点地址要以 https:// 开头" }
    }
}
