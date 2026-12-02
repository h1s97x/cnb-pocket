package dev.h1s97x.cnbpocket.core.store

import android.content.Context

class ActivityReadStore(context: Context) {

    private val prefs = context.getSharedPreferences("cnb_activity_read", Context.MODE_PRIVATE)

    fun isRead(hostId: String, eventKey: String): Boolean =
        prefs.getStringSet(key(hostId), emptySet())?.contains(eventKey) == true

    fun markRead(hostId: String, eventKey: String) {
        val current = prefs.getStringSet(key(hostId), emptySet()).orEmpty()
        if (eventKey in current) return
        prefs.edit().putStringSet(key(hostId), current + eventKey).apply()
    }

    fun markAllRead(hostId: String, eventKeys: Set<String>) {
        if (eventKeys.isEmpty()) return
        val current = prefs.getStringSet(key(hostId), emptySet()).orEmpty()
        prefs.edit().putStringSet(key(hostId), current + eventKeys).apply()
    }

    private fun key(hostId: String) = "read_$hostId"
}
