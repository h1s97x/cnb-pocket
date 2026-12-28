package dev.h1s97x.cnbpocket.core.store

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dev.h1s97x.cnbpocket.core.json.CnbJson
import kotlinx.serialization.Serializable

@Serializable
data class StoredTokens(
    val accessToken: String,
    val refreshToken: String? = null,
    val expiresAt: Long? = null,
    val clientId: String? = null,
    val oauthBaseUrl: String? = null,
    val username: String? = null,
) {
    val isOAuth: Boolean get() = refreshToken != null && clientId != null && oauthBaseUrl != null
    val isUsable: Boolean
        get() = accessToken.isNotBlank() && (expiresAt == null || expiresAt > System.currentTimeMillis() / 1000 || refreshToken != null)
}

@Serializable
data class PendingOAuth(
    val state: String,
    val clientId: String,
    val apiBase: String,
    val webBase: String,
    val redirectUri: String,
    val createdAt: Long,
    val codeVerifier: String? = null,
    val nonce: String? = null,
)

class SecureTokenStore(context: Context) {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        FILE_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun session(hostId: String): StoredTokens? {
        val encoded = prefs.getString(sessionKey(hostId), null)
        if (encoded != null) {
            return runCatching { CnbJson.decodeFromString<StoredTokens>(encoded) }.getOrNull()
        }
        return prefs.getString(key(hostId), null)
            ?.takeIf { it.isNotBlank() }
            ?.let { StoredTokens(accessToken = it) }
    }

    fun clear(hostId: String) {
        prefs.edit().remove(sessionKey(hostId)).remove(key(hostId)).apply()
    }

    fun saveTokens(hostId: String, tokens: StoredTokens) {
        prefs.edit()
            .putString(sessionKey(hostId), CnbJson.encodeToString(tokens))
            .remove(key(hostId))
            .apply()
    }

    @SuppressLint("ApplySharedPref")
    fun savePendingOAuth(pending: PendingOAuth) {
        // 浏览器跳转前必须落盘 state，防止进程回收导致回调无法校验。
        prefs.edit().putString(KEY_PENDING_OAUTH, CnbJson.encodeToString(pending)).commit()
    }

    fun pendingOAuth(): PendingOAuth? =
        prefs.getString(KEY_PENDING_OAUTH, null)?.let {
            runCatching { CnbJson.decodeFromString<PendingOAuth>(it) }.getOrNull()
        }

    fun clearPendingOAuth() {
        prefs.edit().remove(KEY_PENDING_OAUTH).apply()
    }

    private fun key(hostId: String) = "token:$hostId"
    private fun sessionKey(hostId: String) = "session:$hostId"

    private companion object {
        const val FILE_NAME = "cnb_tokens"
        const val KEY_PENDING_OAUTH = "pending_oauth"
    }
}
