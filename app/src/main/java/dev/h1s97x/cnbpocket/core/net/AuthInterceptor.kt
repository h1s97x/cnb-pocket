package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import okhttp3.Interceptor
import okhttp3.Response

/**
 * 每个请求实时读取令牌，这样换令牌不必重建 Retrofit。
 * CNB 的鉴权头固定为 `Authorization: Bearer <访问令牌>`。
 */
class AuthInterceptor(
    private val tokens: SecureTokenStore,
    private val hostId: String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder().header("Accept", "application/json")
        tokens.token(hostId)?.let { builder.header("Authorization", "Bearer $it") }
        return chain.proceed(builder.build())
    }
}
