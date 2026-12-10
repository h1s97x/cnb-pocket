package dev.h1s97x.cnbpocket.core.store

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dev.h1s97x.cnbpocket.core.json.CnbJson
import kotlinx.serialization.Serializable

@Serializable
data class IssueDraft(
    val title: String = "",
    val body: String = "",
    /** 上次提交结果未知（进程被杀、网络中断），重新打开时必须先让用户核对。 */
    val uncertain: Boolean = false,
    val updatedAt: Long,
)

/** 草稿按 账号 + 仓库 + 目标 隔离，换账号不会读到别人的草稿。 */
data class IssueDraftKey(
    val hostId: String,
    val username: String,
    val repo: String,
    val mode: String,
    val number: String = "",
    val commentId: String = "",
)

class IssueDraftStore(context: Context) {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        FILE_NAME,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun load(key: IssueDraftKey): IssueDraft? =
        prefs.getString(storageKey(key), null)?.let {
            runCatching { CnbJson.decodeFromString<IssueDraft>(it) }.getOrNull()
        }

    fun save(key: IssueDraftKey, draft: IssueDraft) {
        prune()
        prefs.edit().putString(storageKey(key), CnbJson.encodeToString(draft)).apply()
    }

    fun clear(key: IssueDraftKey) {
        prefs.edit().remove(storageKey(key)).apply()
    }

    private fun prune() {
        val now = System.currentTimeMillis()
        val entries = prefs.all.mapNotNull { (key, value) ->
            if (!key.startsWith(PREFIX) || value !is String) return@mapNotNull null
            val draft = runCatching { CnbJson.decodeFromString<IssueDraft>(value) }.getOrNull()
            key to (draft?.updatedAt ?: 0L)
        }
        val keep = entries
            .filter { now - it.second <= MAX_AGE_MS }
            .sortedByDescending { it.second }
            .take(MAX_DRAFTS - 1)
            .map { it.first }
            .toSet()
        val obsolete = entries.map { it.first }.filterNot { it in keep }
        if (obsolete.isEmpty()) return
        prefs.edit().apply { obsolete.forEach(::remove) }.apply()
    }

    private fun storageKey(key: IssueDraftKey) =
        "$PREFIX${key.hostId}:${key.username}:${key.repo}:${key.mode}:${key.number}:${key.commentId}"

    private companion object {
        const val FILE_NAME = "cnb_issue_drafts"
        const val PREFIX = "draft:"
        const val MAX_DRAFTS = 20
        const val MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000
    }
}
