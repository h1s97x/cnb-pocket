package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.core.oauth.OAuthTokenManager
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

data class CnbRequestHost(val hostId: String, val sessionGeneration: Long? = null)

class OAuthAuthenticator(
    private val tokens: SecureTokenStore,
    private val sessions: SessionManager,
    private val manager: OAuthTokenManager,
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        val requestHost = response.request.tag(CnbRequestHost::class.java) ?: return null
        val generation = requestHost.sessionGeneration ?: return null
        if (sessions.current()?.host?.id != requestHost.hostId ||
            sessions.current()?.generation != generation
        ) return null
        val hostId = requestHost.hostId
        var retries = 1
        var prior = response.priorResponse
        while (prior != null) {
            retries++
            prior = prior.priorResponse
        }
        if (retries >= 2) return null

        val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ")
            ?: return null
        val refreshed = try {
            runBlocking { manager.refresh(hostId, generation, failedToken) }
        } catch (e: CnbException.Unauthorized) {
            if (sessions.current()?.host?.id == hostId && sessions.current()?.generation == generation) {
                tokens.clear(hostId)
                sessions.invalidate(hostId, generation)
            }
            return null
        } catch (_: Exception) {
            return null
        }
        if (refreshed == null || refreshed.accessToken == failedToken) return null
        if (sessions.current()?.host?.id != hostId || sessions.current()?.generation != generation) return null
        return response.request.newBuilder()
            .header("Authorization", "Bearer ${refreshed.accessToken}")
            .build()
    }
}
