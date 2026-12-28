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

    /** 写操作用：关掉连接失败重试与重定向，避免 POST 被自动重放造成重复提交。 */
    @Synchronized
    fun writeApi(session: CnbSession): CnbApi = client(session, streaming = false, write = true)

    /** 清空所有实例的 HTTP 缓存，并丢弃仍引用旧缓存对象的客户端（下次请求会重新创建）。 */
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

    /**
     * 关闭已失效会话的客户端，并清掉对应实例分区或归属变化的 HTTP 缓存，
     * 避免切换账号/退出登录后把上一个账号的缓存响应发给新账号。
     */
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

    private fun client(session: CnbSession, streaming: Boolean, write: Boolean): CnbApi {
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
        }.api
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

/** 缓存分区名只由 hostId 决定，避免把含 `/`、`:` 的实例地址直接当目录名。 */
internal fun httpCachePartitionName(hostId: String): String =
    CACHE_PARTITION_PREFIX + sha256Hex(hostId).take(CACHE_PARTITION_HASH_LENGTH)

internal fun httpCachePartitionDir(root: File, hostId: String): File =
    File(root, httpCachePartitionName(hostId))

/**
 * 缓存归属标记：用户名已知时用用户名，否则退化为访问令牌的不可逆摘要，
 * 不把原始令牌写到磁盘。
 */
internal fun httpCacheOwner(username: String?, accessToken: String): String {
    val user = username?.trim()?.takeIf { it.isNotEmpty() }
    if (user != null) return "user:$user"
    return "token:" + sha256Hex(accessToken).take(CACHE_PARTITION_HASH_LENGTH)
}

private fun sha256Hex(value: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
}

/**
 * 按 hostId 分区的 OkHttp 缓存目录，并用归属标记保证同一实例下换账号后
 * 不会读到上一个账号的缓存。仅 cacheDir 下的 HTTP 响应，不存令牌。
 */
internal class HttpCacheStore(
    private val root: File,
    private val maxBytes: Long = HTTP_CACHE_MAX_BYTES,
) {
    private val caches = mutableMapOf<String, Cache>()
    private val owners = mutableMapOf<String, String>()

    init {
        cleanupLegacyEntries()
    }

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
     * 确保该实例的缓存分区只属于 owner；归属未知或变化时先清空分区。
     * @return 是否清掉了原有分区/客户端应视为失效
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

    /** 清掉旧版本未分区的缓存目录内容，避免无人认领的旧响应残留。 */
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
