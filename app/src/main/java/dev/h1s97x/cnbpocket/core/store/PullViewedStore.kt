package dev.h1s97x.cnbpocket.core.store

import android.content.Context
import dev.h1s97x.cnbpocket.core.json.CnbJson
import kotlinx.serialization.Serializable

@Serializable
private data class ViewedEntry(
    val updatedAt: Long,
    val paths: List<String>,
)

/** 已阅标记按 账号 + 仓库 + PR + head sha 隔离：PR 推了新提交，旧标记自然失效。 */
data class PullViewedKey(
    val hostId: String,
    val username: String,
    val repo: String,
    val number: String,
    val headSha: String,
)

class PullViewedStore(context: Context) {

    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun viewed(key: PullViewedKey): Set<String> = entry(key)?.paths?.toSet().orEmpty()

    fun setViewed(key: PullViewedKey, path: String, viewed: Boolean) {
        val paths = viewed(key).toMutableSet()
        if (viewed) paths += path else paths -= path
        prune()
        prefs.edit()
            .putString(
                storageKey(key),
                CnbJson.encodeToString(ViewedEntry(System.currentTimeMillis(), paths.toList())),
            )
            .apply()
    }

    private fun entry(key: PullViewedKey): ViewedEntry? =
        prefs.getString(storageKey(key), null)
            ?.let { runCatching { CnbJson.decodeFromString<ViewedEntry>(it) }.getOrNull() }

    private fun prune() {
        val now = System.currentTimeMillis()
        val entries = prefs.all.mapNotNull { (key, value) ->
            if (!key.startsWith(PREFIX) || value !is String) return@mapNotNull null
            key to (runCatching { CnbJson.decodeFromString<ViewedEntry>(value) }.getOrNull()?.updatedAt ?: 0L)
        }
        val keep = entries
            .filter { now - it.second <= MAX_AGE_MS }
            .sortedByDescending { it.second }
            .take(MAX_ENTRIES - 1)
            .map { it.first }
            .toSet()
        val obsolete = entries.map { it.first }.filterNot { it in keep }
        if (obsolete.isEmpty()) return
        prefs.edit().apply { obsolete.forEach(::remove) }.apply()
    }

    private fun storageKey(key: PullViewedKey) =
        "$PREFIX${key.hostId}:${key.username}:${key.repo}:${key.number}:${key.headSha}"

    private companion object {
        const val FILE_NAME = "cnb_pull_viewed"
        const val PREFIX = "viewed:"
        const val MAX_ENTRIES = 50
        const val MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000
    }
}
