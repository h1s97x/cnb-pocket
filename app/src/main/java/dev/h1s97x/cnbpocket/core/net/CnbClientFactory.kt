package dev.h1s97x.cnbpocket.core.net

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dev.h1s97x.cnbpocket.BuildConfig
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.core.oauth.OAuthClient
import dev.h1s97x.cnbpocket.core.oauth.OAuthTokenManager
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

/**
 * 按实例缓存 Retrofit。令牌是每次请求实时从 [SecureTokenStore] 读的，
 * 所以换令牌不用重建客户端；切实例或退出登录时调 [invalidate]。
 */
class CnbClientFactory(
    private val context: Context,
    private val tokens: SecureTokenStore,
    private val sessions: SessionManager,
    private val oauth: OAuthClient,
) {

    private val apis = ConcurrentHashMap<String, CnbApi>()
    private val downloadApis = ConcurrentHashMap<String, CnbApi>()
    private val httpClients = ConcurrentHashMap<String, OkHttpClient>()
    private val cache = Cache(File(context.cacheDir, "http"), MAX_CACHE_BYTES)

    @Synchronized
    fun api(host: CnbHost, session: CnbSession? = null): CnbApi {
        val key = "api:${host.id}:${session?.generation ?: "login"}"
        return apis.getOrPut(key) { build(key, host, session) }
    }

    @Synchronized
    fun downloadApi(host: CnbHost, session: CnbSession): CnbApi {
        val key = "download:${host.id}:${session.generation}"
        return downloadApis.getOrPut(key) { build(key, host, session, streaming = true) }
    }

    @Synchronized
    fun invalidate() {
        apis.clear()
        downloadApis.clear()
        httpClients.values.toList().also { httpClients.clear() }.forEach { client ->
            client.dispatcher.cancelAll()
            client.dispatcher.executorService.shutdown()
            client.connectionPool.evictAll()
        }
    }

    private fun build(key: String, host: CnbHost, session: CnbSession?, streaming: Boolean = false): CnbApi {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .apply { if (!streaming) callTimeout(60, TimeUnit.SECONDS) }
            .apply { if (!streaming) cache(cache) }
            .addInterceptor(AuthInterceptor(tokens, host.id, session?.generation))
            .authenticator(OAuthAuthenticator(tokens, sessions, OAuthTokenManager(tokens, sessions, oauth)))
            .apply { if (BuildConfig.DEBUG) addInterceptor(logging) }
            .build()

        val api = Retrofit.Builder()
            .baseUrl(host.apiBase)
            .client(client)
            .addConverterFactory(CnbJson.asConverterFactory(JSON_MEDIA_TYPE))
            .build()
            .create(CnbApi::class.java)
        httpClients[key] = client
        return api
    }

    private companion object {
        const val MAX_CACHE_BYTES = 20L * 1024 * 1024
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
