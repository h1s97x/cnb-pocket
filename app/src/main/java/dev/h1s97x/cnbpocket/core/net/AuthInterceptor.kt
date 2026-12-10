package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.session.SessionSnapshot
import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val sessions: SessionManager,
    private val session: CnbSession,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val snapshot = sessions.snapshot(session) ?: throw IOException("会话已失效，请重新登录。")
        val request = chain.request().newBuilder()
            .header("Accept", "application/json")
            .header("Authorization", "Bearer ${snapshot.tokens.accessToken}")
            .tag(SessionSnapshot::class.java, snapshot)
            .build()
        return chain.proceed(request)
    }
}
