package dev.h1s97x.cnbpocket.core.store

import android.content.Context
import android.content.SharedPreferences
import dev.h1s97x.cnbpocket.core.CnbHost

/** 非敏感偏好（实例地址）。令牌走 [SecureTokenStore]，不要放这里。 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("cnb_settings", Context.MODE_PRIVATE)

    fun host(): CnbHost {
        val api = prefs.getString(KEY_API_BASE, null) ?: return CnbHost.CNB_COOL
        val web = prefs.getString(KEY_WEB_BASE, null) ?: return CnbHost.CNB_COOL
        return CnbHost.custom(apiBase = api, webBase = web)
    }

    fun saveHost(host: CnbHost) {
        prefs.edit()
            .putString(KEY_API_BASE, host.apiBase)
            .putString(KEY_WEB_BASE, host.webBase)
            .apply()
    }

    fun oauthClientId(hostId: String): String? =
        prefs.getString("oauth_client:$hostId", null)?.takeIf { it.isNotBlank() }

    fun saveOAuthClientId(hostId: String, clientId: String) {
        prefs.edit().putString("oauth_client:$hostId", clientId.trim()).apply()
    }

    private companion object {
        const val KEY_API_BASE = "host_api_base"
        const val KEY_WEB_BASE = "host_web_base"
    }
}
