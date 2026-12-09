package dev.h1s97x.cnbpocket.data.repo

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.ReleaseAsset
import java.io.File
import java.io.IOException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.HttpException

class ReleaseAssetDownloader(
    context: Context,
    private val clients: CnbClientFactory,
) {
    private val appContext = context.applicationContext
    private val downloadRoot = File(
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
        "cnb-releases",
    )

    suspend fun download(session: CnbSession, repoPath: String, asset: ReleaseAsset): File = cnbCall {
        val host = session.host
        val apiBase = host.apiBase.toHttpUrl()
        val downloadUrl = asset.url?.let { runCatching { it.toHttpUrl() }.getOrNull() }
            ?: throw CnbException.InvalidInput("这个附件没有可用的 API 下载地址。")
        if (downloadUrl.scheme != apiBase.scheme || downloadUrl.host != apiBase.host || downloadUrl.port != apiBase.port) {
            throw CnbException.InvalidInput("附件下载地址与当前 CNB 实例不一致。")
        }

        val response = clients.downloadApi(host, session).download(downloadUrl.toString())
        if (!response.isSuccessful) throw HttpException(response)
        val body = response.body() ?: throw IOException("附件响应为空")
        body.use {
            val directory = File(downloadRoot, safeSegment(repoPath)).apply { mkdirs() }
            val fileName = safeFileName(asset.name)
            val partial = File.createTempFile("$fileName-", ".part", directory)
            var completed = false
            try {
                body.byteStream().use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                        }
                    }
                }
                val target = uniqueFile(directory, fileName)
                if (!partial.renameTo(target)) throw IOException("无法保存附件")
                completed = true
                target
            } finally {
                if (!completed) partial.delete()
            }
        }
    }

    fun uri(file: File): Uri =
        FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)

    private fun uniqueFile(directory: File, fileName: String): File {
        if (!File(directory, fileName).exists()) return File(directory, fileName)
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val extension = if (dot > 0) fileName.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = File(directory, "$base ($index)$extension")
            if (!candidate.exists()) return candidate
            index++
        }
    }

    private fun safeSegment(value: String): String =
        value.replace(Regex("[^A-Za-z0-9._-]+"), "_").ifBlank { "repository" }

    private fun safeFileName(value: String): String =
        value.substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .ifBlank { "release-asset" }
            .take(120)
            .let { if (it == "." || it == "..") "release-asset" else it }
}
