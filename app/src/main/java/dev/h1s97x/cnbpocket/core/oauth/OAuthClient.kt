package dev.h1s97x.cnbpocket.core.oauth

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dev.h1s97x.cnbpocket.BuildConfig
import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.ClientInvalidator
import dev.h1s97x.cnbpocket.core.session.SessionManager
import dev.h1s97x.cnbpocket.core.session.SessionSnapshot
import dev.h1s97x.cnbpocket.core.store.StoredTokens
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Url

const val OAUTH_REDIRECT_URI = "cnbpocket://oauth/callback"
const val OAUTH_SCOPES = "openid offline_access"

@Serializable
data class OAuthTokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("token_type") val tokenType: String = "Bearer",
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("scope") val scope: String? = null,
    @SerialName("id_token") val idToken: String? = null,
)

@Serializable
private data class OAuthErrorBody(
    val error: String? = null,
    @SerialName("error_description") val description: String? = null,
)

internal interface OAuthApi {
    @GET
    suspend fun discovery(@Url url: String): Response<OidcDiscovery>

    @GET
    suspend fun jwks(@Url url: String): Response<OidcJwkSet>

    @FormUrlEncoded
    @POST
    suspend fun exchange(
        @Url url: String,
        @Field("grant_type") grantType: String,
        @Field("code") code: String,
        @Field("client_id") clientId: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("code_verifier") codeVerifier: String,
    ): Response<OAuthTokenResponse>

    @FormUrlEncoded
    @POST
    suspend fun refresh(
        @Url url: String,
        @Field("grant_type") grantType: String,
        @Field("refresh_token") refreshToken: String,
        @Field("client_id") clientId: String,
    ): Response<OAuthTokenResponse>

    @FormUrlEncoded
    @POST
    suspend fun revoke(
        @Url url: String,
        @Field("token") token: String,
        @Field("client_id") clientId: String,
    ): Response<Unit>
}

class OAuthClient {
    private val apis = ConcurrentHashMap<String, OAuthApi>()
    private val discoveries = ConcurrentHashMap<String, OidcDiscovery>()
    private val idTokenValidator = OidcIdTokenValidator()
    private val random = SecureRandom()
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

    fun newState(): String = randomToken()

    fun newNonce(): String = randomToken()

    fun newCodeVerifier(): String = randomToken()

    fun codeChallenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(codeVerifier.toByteArray(StandardCharsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    fun authorizationUrl(
        webBase: String,
        clientId: String,
        state: String,
        redirectUri: String,
        codeChallenge: String,
        nonce: String,
        scope: String = OAUTH_SCOPES,
    ): String =
        "${webBase.trimEnd('/')}/oauth2/auth".toHttpUrl().newBuilder()
            .addQueryParameter("client_id", clientId)
            .addQueryParameter("redirect_uri", redirectUri)
            .addQueryParameter("response_type", "code")
            .addQueryParameter("state", state)
            .addQueryParameter("scope", scope)
            .addQueryParameter("nonce", nonce)
            .addQueryParameter("code_challenge", codeChallenge)
            .addQueryParameter("code_challenge_method", "S256")
            .build()
            .toString()

    suspend fun exchange(
        webBase: String,
        clientId: String,
        code: String,
        redirectUri: String,
        codeVerifier: String,
        nonce: String,
    ): OAuthTokenResponse {
        val discovery = discovery(webBase)
        val response = oauthRequest {
            api(webBase).exchange(
                url = discovery.tokenEndpoint,
                grantType = "authorization_code",
                code = code,
                clientId = clientId,
                redirectUri = redirectUri,
                codeVerifier = codeVerifier,
            )
        }.awaitToken()
        val idToken = response.idToken?.takeIf { it.isNotBlank() }
            ?: throw CnbException.InvalidInput("授权服务器未返回身份令牌（id_token），无法确认登录身份。")
        val jwks = fetchJwks(discovery)
        idTokenValidator.validate(
            idToken = idToken,
            jwks = jwks,
            expectedIssuer = discovery.issuer,
            expectedClientId = clientId,
            expectedNonce = nonce,
        )
        return response
    }

    suspend fun refresh(
        webBase: String,
        clientId: String,
        refreshToken: String,
    ): OAuthTokenResponse {
        val discovery = discovery(webBase)
        return oauthRequest {
            api(webBase).refresh(
                url = discovery.tokenEndpoint,
                grantType = "refresh_token",
                refreshToken = refreshToken,
                clientId = clientId,
            )
        }.awaitToken()
    }

    suspend fun revoke(webBase: String, clientId: String, token: String) {
        val discovery = discovery(webBase)
        val endpoint = discovery.revocationEndpoint?.takeIf { it.isNotBlank() }
            ?: "${webBase.trimEnd('/')}/oauth2/revoke"
        val response = oauthRequest {
            api(webBase).revoke(url = endpoint, token = token, clientId = clientId)
        }
        if (!response.isSuccessful) throw response.oauthException()
    }

    private suspend fun discovery(webBase: String): OidcDiscovery {
        val base = webBase.trimEnd('/')
        discoveries[base]?.let { return it }
        val url = "$base/.well-known/openid-configuration"
        val response = oauthRequest { api(base).discovery(url) }
        if (!response.isSuccessful) {
            throw CnbException.Server(
                response.code(),
                "读取实例的 OIDC 登录配置失败（HTTP ${response.code()}），请检查站点地址或稍后重试。",
            )
        }
        val metadata = (response.body() ?: throw CnbException.Unreadable()).validated(base)
        discoveries[base] = metadata
        return metadata
    }

    private suspend fun fetchJwks(discovery: OidcDiscovery): OidcJwkSet {
        val response = oauthRequest { api(discovery.issuer).jwks(discovery.jwksUri) }
        if (!response.isSuccessful) {
            throw CnbException.Server(response.code(), "读取登录公钥失败（HTTP ${response.code()}），请稍后重试。")
        }
        return response.body() ?: throw CnbException.Unreadable()
    }

    private fun OidcDiscovery.validated(webBase: String): OidcDiscovery {
        if (issuer.trimEnd('/') != webBase) {
            throw CnbException.InvalidInput("OIDC 签发方与当前实例地址不一致，请检查站点地址。")
        }
        requireHttps("authorization_endpoint", authorizationEndpoint)
        requireHttps("token_endpoint", tokenEndpoint)
        requireHttps("jwks_uri", jwksUri)
        revocationEndpoint?.takeIf { it.isNotBlank() }?.let { requireHttps("revocation_endpoint", it) }
        if (codeChallengeMethodsSupported.isNotEmpty() && "S256" !in codeChallengeMethodsSupported) {
            throw CnbException.InvalidInput("实例不支持 PKCE S256，无法安全完成登录。")
        }
        if (idTokenSigningAlgValuesSupported.isNotEmpty() && "RS256" !in idTokenSigningAlgValuesSupported) {
            throw CnbException.InvalidInput("实例未启用 RS256 身份令牌签名，无法安全完成登录。")
        }
        if (scopesSupported.isNotEmpty() && "openid" !in scopesSupported) {
            throw CnbException.InvalidInput("实例未启用 OIDC 登录（缺少 openid 范围）。")
        }
        return this
    }

    private fun requireHttps(name: String, value: String) {
        val url = value.toHttpUrlOrNull()
        if (url == null || url.scheme != "https") {
            throw CnbException.InvalidInput("实例返回的 OIDC 配置无效（$name 必须使用 https）。")
        }
    }

    private suspend fun <T> oauthRequest(block: suspend () -> Response<T>): Response<T> = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (error: IOException) {
        throw CnbException.Network(error)
    } catch (error: SerializationException) {
        throw CnbException.Unreadable()
    }

    private fun randomToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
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
            "invalid_scope" -> CnbException.InvalidInput(
                error.description ?: "应用未获得所需授权范围，请检查 CNB 应用登记配置。",
            )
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

class OAuthTokenManager private constructor(
    private val sessions: SessionManager,
    private val refreshTokens: suspend (StoredTokens) -> StoredTokens,
    private val clients: ClientInvalidator?,
) {
    constructor(
        sessions: SessionManager,
        refreshTokens: suspend (StoredTokens) -> StoredTokens,
    ) : this(sessions, refreshTokens, null)

    constructor(
        sessions: SessionManager,
        oauth: OAuthClient,
    ) : this(sessions, oauthRefresh(oauth), null)

    constructor(
        sessions: SessionManager,
        oauth: OAuthClient,
        clients: ClientInvalidator,
    ) : this(sessions, oauthRefresh(oauth), clients)

    private val mutex = Mutex()

    suspend fun refresh(failed: SessionSnapshot): SessionSnapshot? = mutex.withLock {
        val current = sessions.snapshot(failed.session) ?: return@withLock null
        if (current.tokens.accessToken != failed.tokens.accessToken) return@withLock current
        if (!current.tokens.isOAuth) return@withLock null

        val refreshed = try {
            refreshTokens(current.tokens)
        } catch (_: CnbException.Unauthorized) {
            sessions.snapshot(current.session)?.takeIf {
                it.tokens.accessToken == current.tokens.accessToken
            }?.let { failedCurrent ->
                if (sessions.invalidate(failedCurrent)) clients?.invalidateClients()
            }
            return@withLock null
        }
        // 刷新期间可能落盘用户名，但不能因此丢弃仍属于当前令牌的刷新结果。
        val latest = sessions.snapshot(current.session) ?: return@withLock null
        if (latest.tokens.accessToken != current.tokens.accessToken) return@withLock latest
        val stored = latest.tokens.username?.let { refreshed.copy(username = it) } ?: refreshed
        sessions.replaceTokens(latest, stored)
    }
}

private fun oauthRefresh(oauth: OAuthClient): suspend (StoredTokens) -> StoredTokens = { stored ->
    oauth.refresh(
        webBase = requireNotNull(stored.oauthBaseUrl),
        clientId = requireNotNull(stored.clientId),
        refreshToken = requireNotNull(stored.refreshToken),
    ).toStoredTokens(
        previousRefreshToken = stored.refreshToken,
        clientId = stored.clientId,
        oauthBaseUrl = stored.oauthBaseUrl,
    )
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
