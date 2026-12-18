package dev.h1s97x.cnbpocket.core.store

import android.content.Context
import android.content.SharedPreferences
import dev.h1s97x.cnbpocket.core.json.CnbJson
import kotlinx.serialization.Serializable

@Serializable
data class RecentRepo(
    val repo: String,
    val visitedAt: Long,
)

/**
 * 最近浏览过的仓库，按 (实例, 账号) 隔离。只存仓库路径与时间，不含令牌或其他凭据。
 * 旧版本没有按账号分区的记录无法确认归属，不做迁移。
 */
class RecentRepoStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun record(
        hostId: String,
        username: String?,
        repoPath: String,
        now: Long = System.currentTimeMillis(),
    ) {
        val user = username?.takeIf { it.isNotBlank() } ?: return
        if (hostId.isBlank()) return
        val repo = repoPath.trim().trim('/')
        if (repo.isEmpty()) return
        val next = (listOf(RecentRepo(repo, now)) + list(hostId, user).filterNot { it.repo == repo })
            .sortedByDescending { it.visitedAt }
            .take(MAX_ENTRIES)
        prefs.edit().putString(key(hostId, user), CnbJson.encodeToString(next)).apply()
    }

    fun list(hostId: String, username: String?): List<RecentRepo> {
        val user = username?.takeIf { it.isNotBlank() } ?: return emptyList()
        if (hostId.isBlank()) return emptyList()
        return load(hostId, user)
    }

    @Synchronized
    fun clearFor(hostId: String, username: String?) {
        val user = username?.takeIf { it.isNotBlank() } ?: return
        if (hostId.isBlank()) return
        prefs.edit().remove(key(hostId, user)).apply()
    }

    fun clearForAccount(hostId: String, username: String?) = clearFor(hostId, username)

    @Synchronized
    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun load(hostId: String, username: String): List<RecentRepo> =
        prefs.getString(key(hostId, username), null)
            ?.let { runCatching { CnbJson.decodeFromString<List<RecentRepo>>(it) }.getOrNull() }
            .orEmpty()
            .filter { it.repo.isNotBlank() }
            .distinctBy { it.repo }
            .sortedByDescending { it.visitedAt }
            .take(MAX_ENTRIES)

    private fun key(hostId: String, username: String) = "$PREFIX${hostId.length}:$hostId:$username"

    companion object {
        const val MAX_ENTRIES = 30
        private const val FILE_NAME = "cnb_recent_repos"
        private const val PREFIX = "recent:v1:"
    }
}
