package dev.h1s97x.cnbpocket.core.store

import android.content.Context

/** 动态关注范围：未配置表示扫描全部来源，空集表示不扫描，两者语义不同。 */
class ActivityWatchStore(context: Context) {

    private val prefs = context.getSharedPreferences("cnb_activity_watch", Context.MODE_PRIVATE)

    fun isConfigured(hostId: String, username: String): Boolean =
        prefs.getBoolean(configKey(hostId, username), false)

    fun watched(hostId: String, username: String): Set<String> =
        prefs.getStringSet(key(hostId, username), emptySet()).orEmpty()

    fun setWatched(hostId: String, username: String, paths: Set<String>) {
        prefs.edit()
            .putStringSet(key(hostId, username), paths)
            .putBoolean(configKey(hostId, username), true)
            .apply()
    }

    private fun key(hostId: String, username: String) = "watch:$hostId:$username"

    private fun configKey(hostId: String, username: String) = "configured:$hostId:$username"
}
