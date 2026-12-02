package dev.h1s97x.cnbpocket.core.net

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dev.h1s97x.cnbpocket.BuildConfig
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import java.io.File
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
) {

    private val apis = mutableMapOf<String, CnbApi>()

    fun api(host: CnbHost): CnbApi = apis.getOrPut(host.id) { build(host) }

    fun invalidate() = apis.clear()

    private fun build(host: CnbHost): CnbApi {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
        }

        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .cache(Cache(File(context.cacheDir, "http"), MAX_CACHE_BYTES))
            .addInterceptor(AuthInterceptor(tokens, host.id))
            .apply { if (BuildConfig.DEBUG) addInterceptor(logging) }
            .build()

        return Retrofit.Builder()
            .baseUrl(host.apiBase)
            .client(client)
            .addConverterFactory(CnbJson.asConverterFactory(JSON_MEDIA_TYPE))
            .build()
            .create(CnbApi::class.java)
    }

    private companion object {
        const val MAX_CACHE_BYTES = 20L * 1024 * 1024
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
