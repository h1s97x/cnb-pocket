package dev.h1s97x.cnbpocket.core.store

import android.content.Context
import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.core.model.DownloadTask

/** 持久化下载任务记录，供重启后恢复历史与核对文件状态。 */
class DownloadRecordStore(context: Context) {

    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun load(): List<DownloadTask> = prefs.getString(KEY, null)
        ?.let { runCatching { CnbJson.decodeFromString<List<DownloadTask>>(it) }.getOrNull() }
        .orEmpty()

    fun save(tasks: List<DownloadTask>) {
        prefs.edit().putString(KEY, CnbJson.encodeToString(tasks)).apply()
    }

    private companion object {
        const val FILE_NAME = "cnb_downloads"
        const val KEY = "tasks"
    }
}
