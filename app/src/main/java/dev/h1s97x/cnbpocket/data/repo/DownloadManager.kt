package dev.h1s97x.cnbpocket.data.repo

import android.net.Uri
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.DownloadRecordStore
import dev.h1s97x.cnbpocket.data.model.DownloadStatus
import dev.h1s97x.cnbpocket.data.model.DownloadTask
import dev.h1s97x.cnbpocket.data.model.ReleaseAsset
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 下载任务归应用作用域所有：离开详情页、进程内切页面都不会中断，
 * 只有用户取消或应用退出才会停。
 */
class DownloadManager(
    private val downloader: ReleaseAssetDownloader,
    private val records: DownloadRecordStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = ConcurrentHashMap<String, Job>()
    private val _tasks = MutableStateFlow(records.load().map(::settle))
    val tasks = _tasks.asStateFlow()

    init {
        downloader.purgePartials()
    }

    fun start(
        session: CnbSession,
        username: String,
        repoPath: String,
        releaseId: String,
        asset: ReleaseAsset,
    ) {
        val id = taskId(session.host.id, username, repoPath, asset)
        if (jobs[id]?.isActive == true) return
        val directory = downloader.directory(session.host.id, username, repoPath)
        val task = DownloadTask(
            id = id,
            hostId = session.host.id,
            username = username,
            repoPath = repoPath,
            releaseId = releaseId,
            asset = asset,
            status = DownloadStatus.Running,
            createdAt = System.currentTimeMillis(),
        )
        _tasks.value.firstOrNull { it.id == id }?.filePath?.let { File(it).delete() }
        guard(task, directory)?.let { reason ->
            upsert(task.copy(status = DownloadStatus.Failed, error = reason))
            return
        }
        upsert(task)
        jobs[id] = scope.launch { run(session, task, directory) }
    }

    fun cancel(id: String) {
        val job = jobs.remove(id)
        if (job != null) {
            job.cancel()
            return
        }
        update(id) { task ->
            if (task.status == DownloadStatus.Running) {
                task.copy(status = DownloadStatus.Cancelled, error = "已取消。")
            } else {
                task
            }
        }
        records.save(_tasks.value)
    }

    fun retry(session: CnbSession, id: String) {
        val task = _tasks.value.firstOrNull { it.id == id } ?: return
        if (task.hostId != session.host.id) return
        start(session, task.username, task.repoPath, task.releaseId, task.asset)
    }

    /** 删除记录并删掉文件；正在下载的任务先取消。 */
    fun remove(id: String) {
        cancel(id)
        _tasks.value.firstOrNull { it.id == id }?.filePath?.let { File(it).delete() }
        _tasks.update { tasks -> tasks.filterNot { it.id == id } }
        records.save(_tasks.value)
    }

    fun clearFinished(hostId: String, username: String) {
        val finished = _tasks.value.filter {
            it.hostId == hostId && it.username == username && it.status != DownloadStatus.Running
        }
        if (finished.isEmpty()) return
        finished.forEach { task -> task.filePath?.let { File(it).delete() } }
        val removed = finished.map { it.id }.toSet()
        _tasks.update { tasks -> tasks.filterNot { it.id in removed } }
        records.save(_tasks.value)
    }

    fun usedBytes(hostId: String, username: String): Long =
        _tasks.value.filter { it.hostId == hostId && it.username == username }.sumOf { it.bytes }

    fun uriFor(task: DownloadTask): Uri? =
        task.filePath?.takeIf { File(it).isFile }?.let { downloader.uri(File(it)) }

    private suspend fun run(session: CnbSession, task: DownloadTask, directory: File) {
        try {
            var lastEmit = 0L
            val result = downloader.download(session, directory, task.asset) { downloaded, total ->
                val now = System.currentTimeMillis()
                if (now - lastEmit < PROGRESS_INTERVAL_MS) return@download
                lastEmit = now
                update(task.id) { it.copy(downloaded = downloaded, total = total) }
            }
            update(task.id) {
                it.copy(
                    status = DownloadStatus.Completed,
                    downloaded = result.bytes,
                    total = result.bytes,
                    bytes = result.bytes,
                    filePath = result.file.absolutePath,
                    verification = result.verification,
                    error = null,
                )
            }
        } catch (error: CancellationException) {
            update(task.id) { it.copy(status = DownloadStatus.Cancelled, error = "已取消。", filePath = null) }
            throw error
        } catch (error: Throwable) {
            update(task.id) { it.copy(status = DownloadStatus.Failed, error = message(error), filePath = null) }
        } finally {
            jobs.remove(task.id)
            records.save(_tasks.value)
        }
    }

    /** 空间上限与磁盘余量都只拦已知大小的附件；大小未知时由下载过程自己报错。 */
    private fun guard(task: DownloadTask, directory: File): String? {
        val expected = task.asset.size
        if (expected <= 0) return null
        val used = usedBytes(task.hostId, task.username)
        if (used + expected > CAP_BYTES) {
            return "下载目录已用 ${used / MEGABYTE} MB，上限 ${CAP_BYTES / MEGABYTE} MB，先清理再下载。"
        }
        if (downloader.freeBytes(directory) < expected + RESERVE_BYTES) {
            return "设备剩余空间不足，至少需要 ${(expected + RESERVE_BYTES) / MEGABYTE} MB。"
        }
        return null
    }

    private fun upsert(task: DownloadTask) {
        _tasks.update { tasks -> tasks.filterNot { it.id == task.id } + task }
        records.save(_tasks.value)
    }

    private fun update(id: String, transform: (DownloadTask) -> DownloadTask) {
        _tasks.update { tasks -> tasks.map { if (it.id == id) transform(it) else it } }
    }

    /** 进程重启后把没跑完的任务落到终态，记录指向的文件不存在时同样不能当完成。 */
    private fun settle(task: DownloadTask): DownloadTask = when {
        task.status == DownloadStatus.Running ->
            task.copy(status = DownloadStatus.Cancelled, error = "下载被中断（应用已退出）。")
        task.status == DownloadStatus.Completed && task.filePath?.let { File(it).isFile } != true ->
            task.copy(status = DownloadStatus.Failed, error = "文件已不存在，请重新下载。", filePath = null)
        else -> task
    }

    private fun message(error: Throwable): String =
        (error as? CnbException)?.message ?: error.message ?: "下载失败。"

    private fun taskId(hostId: String, username: String, repoPath: String, asset: ReleaseAsset) =
        "$hostId|$username|$repoPath|${asset.id.ifBlank { asset.name }}"

    companion object {
        const val CAP_BYTES = 512L * 1024 * 1024
        private const val RESERVE_BYTES = 32L * 1024 * 1024
        private const val MEGABYTE = 1024L * 1024
        private const val PROGRESS_INTERVAL_MS = 200L
    }
}
