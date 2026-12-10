package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.core.oauth.OAuthTokenManager
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.session.SessionSnapshot
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

class OAuthAuthenticator(
    private val sessions: SessionManager,
    private val manager: OAuthTokenManager,
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        val failed = response.request.tag(SessionSnapshot::class.java) ?: return null
        val apiBase = failed.session.host.apiBase.toHttpUrl()
        val url = response.request.url
        if (url.scheme != apiBase.scheme || url.host != apiBase.host || url.port != apiBase.port) return null
        if (response.request.header("Authorization") != "Bearer ${failed.tokens.accessToken}") return null
        if (response.priorResponse != null) return null

        val refreshed = try {
            runBlocking { manager.refresh(failed) }
        } catch (_: Exception) {
            return null
        } ?: return null
        if (!sessions.isCurrent(refreshed.session)) return null
        return response.request.newBuilder()
            .header("Authorization", "Bearer ${refreshed.tokens.accessToken}")
            .tag(SessionSnapshot::class.java, refreshed)
            .build()
    }
}
