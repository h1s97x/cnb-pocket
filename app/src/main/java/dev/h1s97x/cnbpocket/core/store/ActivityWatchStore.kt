package dev.h1s97x.cnbpocket.core.store

import android.content.Context

/**
 * 动态关注的仓库。没配置过等于「我参与的和星标的全部」，
 * 配置成空集等于一个都不扫，两种状态必须能区分。
 */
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
