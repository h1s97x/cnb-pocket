package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(
    private val tokens: SecureTokenStore,
    private val hostId: String,
    private val sessionGeneration: Long?,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
            .header("Accept", "application/json")
            .tag(CnbRequestHost::class.java, CnbRequestHost(hostId, sessionGeneration))
        tokens.token(hostId)?.let { builder.header("Authorization", "Bearer $it") }
        return chain.proceed(builder.build())
    }
}
