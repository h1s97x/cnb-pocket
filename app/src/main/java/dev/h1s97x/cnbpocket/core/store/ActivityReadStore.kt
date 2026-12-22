package dev.h1s97x.cnbpocket.core.store

import android.content.Context

class ActivityReadStore(context: Context) {

    private val prefs = context.getSharedPreferences("cnb_activity_read", Context.MODE_PRIVATE)

    fun isRead(hostId: String, username: String?, eventKey: String): Boolean =
        !username.isNullOrBlank() &&
            prefs.getStringSet(key(hostId, username), emptySet())?.contains(eventKey) == true

    fun markRead(hostId: String, username: String?, eventKey: String) {
        if (username.isNullOrBlank()) return
        val current = prefs.getStringSet(key(hostId, username), emptySet()).orEmpty()
        if (eventKey in current) return
        prefs.edit().putStringSet(key(hostId, username), current + eventKey).apply()
    }

    fun markAllRead(hostId: String, username: String?, eventKeys: Set<String>) {
        if (username.isNullOrBlank() || eventKeys.isEmpty()) return
        val current = prefs.getStringSet(key(hostId, username), emptySet()).orEmpty()
        prefs.edit().putStringSet(key(hostId, username), current + eventKeys).apply()
    }

    // 旧实例级记录无法确认账号归属，不迁入新的账号分区。
    private fun key(hostId: String, username: String) = "read:v2:${hostId.length}:$hostId:$username"
}
