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
import dev.h1s97x.cnbpocket.data.model.CnbUser
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

class CnbClientFactory(
    context: Context,
    private val sessions: SessionManager,
    oauth: OAuthClient,
) {
    private class SessionClient(val session: CnbSession, val http: OkHttpClient, val api: CnbApi)

    private val clients = mutableMapOf<String, SessionClient>()
    private val cache = Cache(File(context.cacheDir, "http"), MAX_CACHE_BYTES)
    private val authenticator = OAuthAuthenticator(sessions, OAuthTokenManager(sessions, oauth))

    @Synchronized
    fun api(session: CnbSession): CnbApi = client(session, streaming = false, write = false)

    @Synchronized
    fun downloadApi(session: CnbSession): CnbApi = client(session, streaming = true, write = false)

    /** 写操作用：关掉连接失败重试与重定向，避免 POST 被自动重放造成重复提交。 */
    @Synchronized
    fun writeApi(session: CnbSession): CnbApi = client(session, streaming = false, write = true)

    suspend fun validateCredentials(host: CnbHost, token: String): CnbUser {
        val client = clientBuilder(streaming = false)
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer $token")
                    .build())
            }
            .build()
        return try {
            createApi(host, client).currentUser()
        } finally {
            close(client)
        }
    }

    @Synchronized
    fun invalidate() {
        val obsolete = clients.filterValues { !sessions.isCurrent(it.session) }
        obsolete.forEach { (key, client) ->
            clients.remove(key)
            close(client.http)
        }
    }

    private fun client(session: CnbSession, streaming: Boolean, write: Boolean): CnbApi {
        invalidate()
        if (!sessions.isCurrent(session)) throw IOException("会话已失效，请重新登录。")
        val key = "${session.host.id}:${session.generation}:$streaming:$write"
        return clients.getOrPut(key) {
            val http = clientBuilder(streaming)
                .apply { if (!streaming && !write) cache(cache) }
                .apply {
                    if (write) {
                        retryOnConnectionFailure(false)
                        followRedirects(false)
                        followSslRedirects(false)
                    }
                }
                .addInterceptor(AuthInterceptor(sessions, session))
                .authenticator(authenticator)
                .build()
            SessionClient(session, http, createApi(session.host, http))
        }.api
    }

    private fun clientBuilder(streaming: Boolean): OkHttpClient.Builder = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .apply { if (!streaming) callTimeout(60, TimeUnit.SECONDS) }
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader("Authorization")
                })
            }
        }

    private fun createApi(host: CnbHost, client: OkHttpClient): CnbApi = Retrofit.Builder()
        .baseUrl(host.apiBase)
        .client(client)
        .addConverterFactory(CnbJson.asConverterFactory(JSON_MEDIA_TYPE))
        .build()
        .create(CnbApi::class.java)

    private fun close(client: OkHttpClient) {
        client.dispatcher.cancelAll()
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
    }

    private companion object {
        const val MAX_CACHE_BYTES = 20L * 1024 * 1024
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
