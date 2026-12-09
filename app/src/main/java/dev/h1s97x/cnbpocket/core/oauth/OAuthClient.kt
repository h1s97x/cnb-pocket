package dev.h1s97x.cnbpocket.core.oauth

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dev.h1s97x.cnbpocket.BuildConfig
import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.store.SecureTokenStore
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

const val OAUTH_REDIRECT_URI = "cnbpocket://oauth/callback"

@Serializable
data class OAuthTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("scope") val scope: String? = null,
)

@Serializable
private data class OAuthErrorBody(
    val error: String? = null,
    @SerialName("error_description") val description: String? = null,
)

interface OAuthApi {
    @FormUrlEncoded
    @POST("oauth2/token")
    suspend fun exchange(
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("code") code: String,
        @Field("client_id") clientId: String,
        @Field("redirect_uri") redirectUri: String,
    ): Response<OAuthTokenResponse>

    @FormUrlEncoded
    @POST("oauth2/token")
    suspend fun refresh(
        @Field("grant_type") grantType: String = "refresh_token",
        @Field("refresh_token") refreshToken: String,
        @Field("client_id") clientId: String,
    ): Response<OAuthTokenResponse>

    @FormUrlEncoded
    @POST("oauth2/revoke")
    suspend fun revoke(
        @Field("token") token: String,
        @Field("client_id") clientId: String,
    ): Response<Unit>
}

class OAuthClient {
    private val apis = ConcurrentHashMap<String, OAuthApi>()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                })
            }
        }
        .build()

    fun newState(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun authorizationUrl(webBase: String, clientId: String, state: String): String =
        "${webBase.trimEnd('/')}/oauth2/auth".toHttpUrl().newBuilder()
            .addQueryParameter("client_id", clientId)
            .addQueryParameter("redirect_uri", OAUTH_REDIRECT_URI)
            .addQueryParameter("response_type", "code")
            .addQueryParameter("state", state)
            .build()
            .toString()

    suspend fun exchange(
        webBase: String,
        clientId: String,
        code: String,
    ): OAuthTokenResponse = api(webBase).exchange(code = code, clientId = clientId, redirectUri = OAUTH_REDIRECT_URI)
        .awaitToken()

    suspend fun refresh(
        webBase: String,
        clientId: String,
        refreshToken: String,
    ): OAuthTokenResponse = api(webBase).refresh(refreshToken = refreshToken, clientId = clientId).awaitToken()

    suspend fun revoke(webBase: String, clientId: String, token: String) {
        val response = api(webBase).revoke(token = token, clientId = clientId)
        if (!response.isSuccessful) throw response.oauthException()
    }

    private fun Response<OAuthTokenResponse>.awaitToken(): OAuthTokenResponse {
        if (isSuccessful) return body() ?: throw CnbException.Server(code(), "授权服务器未返回令牌", null)
        throw oauthException()
    }

    private fun Response<*>.oauthException(): CnbException {
        val error = runCatching {
            errorBody()?.string()?.let { CnbJson.decodeFromString<OAuthErrorBody>(it) }
        }.getOrNull()
        return when (error?.error) {
            "invalid_client" -> CnbException.InvalidInput("OAuth Client ID 不正确，请检查 CNB 应用登记的 Client ID。")
            "invalid_grant", "invalid_token" -> CnbException.Unauthorized()
            "invalid_request" -> CnbException.InvalidInput(error.description ?: "授权请求无效，请重新发起登录。")
            else -> CnbException.Server(
                code(),
                error?.description ?: "授权服务返回 ${code()}，请稍后重试。",
            )
        }
    }

    private fun api(webBase: String): OAuthApi = apis.getOrPut(webBase.trimEnd('/')) {
        Retrofit.Builder()
            .baseUrl("${webBase.trimEnd('/')}/")
            .client(client)
            .addConverterFactory(CnbJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(OAuthApi::class.java)
    }
}

class OAuthTokenManager(
    private val tokens: SecureTokenStore,
    private val sessions: SessionManager,
    private val oauth: OAuthClient,
) {
    private val mutex = Mutex()

    suspend fun refresh(hostId: String, generation: Long, failedAccessToken: String): StoredTokens? = mutex.withLock {
        val session = sessions.current()?.takeIf { it.host.id == hostId && it.generation == generation }
            ?: return@withLock null
        val current = tokens.session(hostId) ?: return@withLock null
        val tokenRevision = tokens.revision(hostId)
        if (current.accessToken != failedAccessToken) return@withLock current
        val refreshToken = current.refreshToken ?: return@withLock current
        val clientId = current.clientId ?: return@withLock current
        val webBase = current.oauthBaseUrl ?: return@withLock current

        val response = oauth.refresh(webBase, clientId, refreshToken)
        if (!sessions.isCurrent(session)) return@withLock null
        val refreshed = response.toStoredTokens(
            previousRefreshToken = refreshToken,
            clientId = clientId,
            oauthBaseUrl = webBase,
        )
        return if (tokens.saveTokensIfUnchanged(hostId, tokenRevision, refreshed)) {
            refreshed
        } else {
            null
        }
    }
}

internal fun OAuthTokenResponse.toStoredTokens(
    previousRefreshToken: String? = null,
    clientId: String? = null,
    oauthBaseUrl: String? = null,
): StoredTokens = StoredTokens(
    accessToken = accessToken,
    refreshToken = refreshToken ?: previousRefreshToken,
    expiresAt = expiresIn?.let { System.currentTimeMillis() / 1000 + it },
    clientId = clientId,
    oauthBaseUrl = oauthBaseUrl,
)
