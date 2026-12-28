package dev.h1s97x.cnbpocket.data.repo

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import androidx.core.content.FileProvider
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.ReleaseAsset
import dev.h1s97x.cnbpocket.core.model.Verification
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.HttpUrl.Companion.toHttpUrl
import retrofit2.HttpException

data class DownloadedAsset(
    val file: File,
    val bytes: Long,
    val verification: Verification,
)

class ReleaseAssetDownloader(
    context: Context,
    private val clients: CnbClientFactory,
) {
    private val appContext = context.applicationContext
    private val root = File(
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
        "cnb-releases",
    )

    /** 按实例 / 账号 / 仓库分目录，换账号不会看到也不会覆盖别人的文件。 */
    fun directory(hostId: String, username: String, repoPath: String): File =
        File(File(File(root, safeSegment(hostId)), safeSegment(username)), safeSegment(repoPath))

    fun freeBytes(directory: File): Long {
        val existing = generateSequence(directory) { it.parentFile }.firstOrNull { it.exists() } ?: return Long.MAX_VALUE
        return StatFs(existing.absolutePath).availableBytes
    }

    /** 进程被杀留下的 .part 永远不算完成文件，启动时直接清掉。 */
    fun purgePartials() {
        if (!root.exists()) return
        root.walkTopDown().filter { it.isFile && it.name.endsWith(".part") }.forEach { it.delete() }
    }

    /**
     * 先写临时文件，校验通过才改名成正式文件；
     * 中途失败、取消或校验不一致都会把残包删掉。
     */
    suspend fun download(
        session: CnbSession,
        directory: File,
        asset: ReleaseAsset,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ): DownloadedAsset = cnbCall {
        val apiBase = session.host.apiBase.toHttpUrl()
        val downloadUrl = asset.url?.let { runCatching { it.toHttpUrl() }.getOrNull() }
            ?: throw CnbException.InvalidInput("这个附件没有可用的 API 下载地址。")
        if (downloadUrl.scheme != apiBase.scheme || downloadUrl.host != apiBase.host || downloadUrl.port != apiBase.port) {
            throw CnbException.InvalidInput("附件下载地址与当前 CNB 实例不一致。")
        }

        val response = clients.downloadApi(session).download(downloadUrl.toString())
        if (!response.isSuccessful) throw HttpException(response)
        val body = response.body() ?: throw IOException("附件响应为空")
        body.use {
            val total = body.contentLength().takeIf { length -> length > 0 } ?: 0L
            directory.mkdirs()
            val fileName = safeFileName(asset.name)
            val partial = File.createTempFile("$fileName-", ".part", directory)
            val algorithm = digestAlgorithm(asset.hashAlgo)
            val digest = algorithm?.let { MessageDigest.getInstance(it) }
            var completed = false
            var written = 0L
            try {
                body.byteStream().use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            digest?.update(buffer, 0, count)
                            written += count
                            onProgress(written, total)
                        }
                    }
                }
                if (total > 0 && written != total) {
                    throw IOException("下载不完整：拿到 $written 字节，应为 $total 字节。")
                }
                val verification = verify(asset, algorithm, digest)
                val target = uniqueFile(directory, fileName)
                if (!partial.renameTo(target)) throw IOException("无法保存附件")
                completed = true
                DownloadedAsset(target, written, verification)
            } finally {
                if (!completed) partial.delete()
            }
        }
    }

    fun uri(file: File): Uri =
        FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)

    private fun verify(asset: ReleaseAsset, algorithm: String?, digest: MessageDigest?): Verification {
        val expected = asset.hashValue?.trim()?.takeIf { it.isNotEmpty() } ?: return Verification.NotProvided
        if (algorithm == null || digest == null) return Verification.Unsupported
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (!actual.equals(expected, ignoreCase = true)) {
            throw CnbException.InvalidInput(
                "校验不一致：接口给的 ${asset.hashAlgo} 是 $expected，实际是 $actual。文件已丢弃。",
            )
        }
        return Verification.Matched
    }

    private fun digestAlgorithm(algorithm: String?): String? =
        when (algorithm?.trim()?.lowercase()?.replace("-", "")) {
            "sha256" -> "SHA-256"
            "sha1" -> "SHA-1"
            "md5" -> "MD5"
            else -> null
        }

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

    /** 清洗后可能撞名（不同仓库名都变成一串下划线），所以改名时补一段稳定后缀保住隔离。 */
    private fun safeSegment(value: String): String {
        val cleaned = value.replace(Regex("[^A-Za-z0-9._-]+"), "_").ifBlank { "repository" }
        return if (cleaned == value) cleaned else "$cleaned-${value.hashCode().toUInt().toString(16)}"
    }

    private fun safeFileName(value: String): String =
        value.substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]+"), "_")
            .ifBlank { "release-asset" }
            .take(120)
            .let { if (it == "." || it == "..") "release-asset" else it }
}
