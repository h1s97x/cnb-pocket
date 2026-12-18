package dev.h1s97x.cnbpocket.core.store

import android.content.Context
import android.content.SharedPreferences
import dev.h1s97x.cnbpocket.core.json.CnbJson
import kotlinx.serialization.Serializable

@Serializable
data class ReadingPosition(
    val repo: String,
    val ref: String,
    val path: String,
    val index: Int,
    val offset: Int = 0,
    val updatedAt: Long,
)

/**
 * 目录/文件阅读位置，按 (实例, 账号, 仓库, 分支/提交, 路径) 隔离并限制每个账号的记录总数。
 * 无法确认账号归属时既不读也不写，避免跨账号串数据。
 */
class ReadingPositionStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun save(
        hostId: String,
        username: String?,
        repoPath: String,
        ref: String?,
        path: String,
        index: Int,
        offset: Int = 0,
        now: Long = System.currentTimeMillis(),
    ) {
        val user = username?.takeIf { it.isNotBlank() } ?: return
        if (hostId.isBlank()) return
        val repo = repoPath.trim().trim('/')
        if (repo.isEmpty()) return
        val cleanRef = ref?.trim().orEmpty()
        val cleanPath = path.trim('/')
        val entry = ReadingPosition(
            repo = repo,
            ref = cleanRef,
            path = cleanPath,
            index = index.coerceAtLeast(0),
            offset = offset.coerceAtLeast(0),
            updatedAt = now,
        )
        val next = (listOf(entry) + loadAccount(hostId, user).filterNot { it.matches(repo, cleanRef, cleanPath) })
            .sortedByDescending { it.updatedAt }
            .take(MAX_ENTRIES)
        prefs.edit().putString(key(hostId, user), CnbJson.encodeToString(next)).apply()
    }

    fun load(
        hostId: String,
        username: String?,
        repoPath: String,
        ref: String?,
        path: String,
    ): ReadingPosition? {
        val user = username?.takeIf { it.isNotBlank() } ?: return null
        if (hostId.isBlank()) return null
        val repo = repoPath.trim().trim('/')
        if (repo.isEmpty()) return null
        val cleanRef = ref?.trim().orEmpty()
        val cleanPath = path.trim('/')
        return loadAccount(hostId, user)
            .firstOrNull { it.matches(repo, cleanRef, cleanPath) }
            ?.let { it.copy(index = it.index.coerceAtLeast(0), offset = it.offset.coerceAtLeast(0)) }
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

    private fun loadAccount(hostId: String, username: String): List<ReadingPosition> =
        prefs.getString(key(hostId, username), null)
            ?.let { runCatching { CnbJson.decodeFromString<List<ReadingPosition>>(it) }.getOrNull() }
            .orEmpty()
            .filter { it.repo.isNotBlank() }
            .sortedByDescending { it.updatedAt }
            .take(MAX_ENTRIES)

    private fun ReadingPosition.matches(repo: String, ref: String, path: String): Boolean =
        this.repo == repo && this.ref == ref && this.path == path

    private fun key(hostId: String, username: String) = "$PREFIX${hostId.length}:$hostId:$username"

    companion object {
        const val MAX_ENTRIES = 200
        private const val FILE_NAME = "cnb_reading_positions"
        private const val PREFIX = "position:v1:"
    }
}
