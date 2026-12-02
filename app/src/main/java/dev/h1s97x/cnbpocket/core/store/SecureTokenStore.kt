package dev.h1s97x.cnbpocket.core.store

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * 访问令牌的加密存储，按 CNB 实例隔离。
 *
 * 密钥由 Android Keystore 托管，`allowBackup=false` 保证令牌不会随云备份离开设备。
 */
class SecureTokenStore(context: Context) {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        FILE_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun token(hostId: String): String? =
        prefs.getString(key(hostId), null)?.takeIf { it.isNotBlank() }

    fun save(hostId: String, token: String) {
        prefs.edit().putString(key(hostId), token.trim()).apply()
    }

    fun clear(hostId: String) {
        prefs.edit().remove(key(hostId)).apply()
    }

    private fun key(hostId: String) = "token:$hostId"

    private companion object {
        const val FILE_NAME = "cnb_tokens"
    }
}
