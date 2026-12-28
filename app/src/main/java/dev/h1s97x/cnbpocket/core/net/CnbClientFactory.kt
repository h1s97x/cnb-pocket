package dev.h1s97x.cnbpocket.core.net

import android.content.Context
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dev.h1s97x.cnbpocket.BuildConfig
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.core.oauth.OAuthClient
import dev.h1s97x.cnbpocket.core.oauth.OAuthTokenManager
import dev.h1s97x.cnbpocket.core.session.ClientInvalidator
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.model.CnbUser
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import okhttp3.Cache
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

class CnbClientFactory(
    context: Context,
    private val sessions: SessionManager,
    oauth: OAuthClient,
) : ClientInvalidator {
    private class SessionClient(
        val session: CnbSession,
        val http: OkHttpClient,
        val api: CnbApi,
        val usesCache: Boolean = false,
    )

    private val clients = mutableMapOf<String, SessionClient>()
    private val cacheStore = HttpCacheStore(File(context.cacheDir, HTTP_CACHE_DIR))
    private val authenticator = OAuthAuthenticator(sessions, OAuthTokenManager(sessions, oauth, this))

    @Synchronized
    fun api(session: CnbSession): CnbApi = client(session, streaming = false, write = false)

    @Synchronized
    fun downloadApi(session: CnbSession): CnbApi = client(session, streaming = true, write = false)

    /** 写请求客户端：禁用连接重试与重定向，防止 POST 被重放。 */
    @Synchronized
    fun writeApi(session: CnbSession): CnbApi = client(session, streaming = false, write = true)

    /** 复用当前会话的认证与缓存客户端，创建生成的 OpenAPI 服务接口。 */
    @Synchronized
    fun <T> generatedApi(session: CnbSession, service: Class<T>): T {
        val http = sessionClient(session, streaming = false, write = false).http
        return Retrofit.Builder()
            .baseUrl(session.host.apiBase)
            .client(http)
            .addConverterFactory(CnbJson.asConverterFactory(JSON_MEDIA_TYPE))
            .build()
            .create(service)
    }

    /** 清空全部实例的 HTTP 缓存并丢弃关联客户端。 */
    @Synchronized
    fun clearCaches() {
        val cachedClients = clients.filterValues { it.usesCache }
        cachedClients.forEach { (key, client) ->
            clients.remove(key)
            close(client.http)
        }
        cacheStore.clearAll()
    }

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

    /** 回收失效会话的客户端与缓存分区，防止切换账号后读取上一账号的响应。 */
    override fun invalidateClients() = invalidate()

    @Synchronized
    fun invalidate() {
        val obsolete = clients.filterValues { !sessions.isCurrent(it.session) }
        val hostsToClear = mutableSetOf<String>()
        obsolete.forEach { (key, client) ->
            clients.remove(key)
            close(client.http)
            hostsToClear += client.session.host.id
        }

        val current = sessions.current()
        if (current == null) {
            cacheStore.clearAll()
            return
        }
        val tokens = sessions.snapshot(current)?.tokens
        val ownerChanged = tokens != null &&
            cacheStore.reconcile(current.host.id, httpCacheOwner(tokens.username, tokens.accessToken))
        if (ownerChanged) {
            val stale = clients.filterValues { it.session.host.id == current.host.id }
            stale.forEach { (key, client) ->
                clients.remove(key)
                close(client.http)
            }
        }
        hostsToClear.forEach { hostId ->
            if (clients.values.none { it.session.host.id == hostId } && !(ownerChanged && hostId == current.host.id)) {
                cacheStore.clearHost(hostId)
            }
        }
    }

    private fun client(session: CnbSession, streaming: Boolean, write: Boolean): CnbApi =
        sessionClient(session, streaming, write).api

    private fun sessionClient(session: CnbSession, streaming: Boolean, write: Boolean): SessionClient {
        invalidate()
        if (!sessions.isCurrent(session)) throw IOException("会话已失效，请重新登录。")
        val key = "${session.host.id}:${session.generation}:$streaming:$write"
        return clients.getOrPut(key) {
            val tokens = sessions.snapshot(session)?.tokens
            val cache = if (!streaming && !write && tokens != null) {
                cacheStore.cacheFor(session.host.id, httpCacheOwner(tokens.username, tokens.accessToken))
            } else {
                null
            }
            val http = clientBuilder(streaming)
                .apply { if (cache != null) cache(cache) }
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
            SessionClient(session, http, createApi(session.host, http), usesCache = cache != null)
        }
    }

    private fun clientBuilder(streaming: Boolean): OkHttpClient.Builder = OkHttpClient.Builder()
        .dispatcher(
            Dispatcher().apply {
                maxRequests = 64
                maxRequestsPerHost = 16
            },
        )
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
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}

internal const val HTTP_CACHE_DIR = "http"
internal const val HTTP_CACHE_MAX_BYTES = 10L * 1024 * 1024
private const val CACHE_PARTITION_PREFIX = "host-"
private const val CACHE_OWNER_SUFFIX = ".owner"
private const val CACHE_PARTITION_HASH_LENGTH = 16

/** 仅按 hostId 生成分区名，避免实例地址中的 `/`、`:` 进入文件路径。 */
internal fun httpCachePartitionName(hostId: String): String =
    CACHE_PARTITION_PREFIX + sha256Hex(hostId).take(CACHE_PARTITION_HASH_LENGTH)

internal fun httpCachePartitionDir(root: File, hostId: String): File =
    File(root, httpCachePartitionName(hostId))

/** 生成缓存归属标记：优先用户名，否则使用访问令牌的不可逆摘要，禁止写入原始令牌。 */
internal fun httpCacheOwner(username: String?, accessToken: String): String {
    val user = username?.trim()?.takeIf { it.isNotEmpty() }
    if (user != null) return "user:$user"
    return "token:" + sha256Hex(accessToken).take(CACHE_PARTITION_HASH_LENGTH)
}

private fun sha256Hex(value: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

internal class HttpCacheStore(
    private val root: File,
    private val maxBytes: Long = HTTP_CACHE_MAX_BYTES,
) {
    private val caches = mutableMapOf<String, Cache>()
    private val owners = mutableMapOf<String, String>()

    init {
        cleanupLegacyEntries()
    }

/** 按 hostId 与归属标记隔离的 OkHttp 缓存，仅保存 HTTP 响应，不保存令牌。 */
    @Synchronized
    fun cacheFor(hostId: String, owner: String): Cache {
        reconcile(hostId, owner)
        return caches.getOrPut(hostId) {
            val dir = partitionDir(hostId)
            dir.mkdirs()
            Cache(dir, maxBytes)
        }
    }

    /**
     * 确保实例缓存分区归属 owner，归属变化时清空分区。
     *
     * @return 是否清空了原有分区，调用方应据此丢弃关联客户端
     */
    @Synchronized
    fun reconcile(hostId: String, owner: String): Boolean {
        if (owners[hostId] == owner) return false
        val marker = ownerFile(hostId)
        val previous = if (marker.isFile) runCatching { marker.readText() }.getOrNull() else null
        if (previous == owner) {
            owners[hostId] = owner
            return false
        }
        clearHost(hostId)
        marker.parentFile?.mkdirs()
        if (runCatching { marker.writeText(owner) }.isSuccess) {
            owners[hostId] = owner
        }
        return true
    }

    @Synchronized
    fun clearHost(hostId: String) {
        owners.remove(hostId)
        caches.remove(hostId)?.let { cache ->
            runCatching { cache.evictAll() }
            runCatching { cache.delete() }
        }
        runCatching { partitionDir(hostId).deleteRecursively() }
        runCatching { ownerFile(hostId).delete() }
    }

    @Synchronized
    fun clearAll() {
        owners.clear()
        caches.keys.toList().forEach { hostId ->
            caches.remove(hostId)?.let { cache ->
                runCatching { cache.evictAll() }
                runCatching { cache.delete() }
            }
        }
        runCatching { root.deleteRecursively() }
    }

    fun partitionDir(hostId: String): File = httpCachePartitionDir(root, hostId)

    private fun ownerFile(hostId: String): File =
        File(root, httpCachePartitionName(hostId) + CACHE_OWNER_SUFFIX)

    private fun cleanupLegacyEntries() {
        val entries = root.listFiles() ?: return
        entries.forEach { entry ->
            val name = entry.name
            val knownPartition = name.startsWith(CACHE_PARTITION_PREFIX) &&
                (name.endsWith(CACHE_OWNER_SUFFIX) || name.length == CACHE_PARTITION_PREFIX.length + CACHE_PARTITION_HASH_LENGTH)
            if (!knownPartition) runCatching { entry.deleteRecursively() }
        }
    }
}
