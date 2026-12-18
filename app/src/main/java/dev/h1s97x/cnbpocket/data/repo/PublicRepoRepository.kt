package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbException
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

data class PublicExample(
    val repoPath: String,
    val title: String,
    val description: String,
)

data class PublicReadme(
    val text: String,
    val truncated: Boolean,
)

const val PUBLIC_README_MAX_BYTES = 512 * 1024

val PUBLIC_EXAMPLES = listOf(
    PublicExample("examples/showcase", "官方示例仓库", "从真实项目中了解 CNB 与云原生构建"),
    PublicExample("cnb/plugins/market", "构建插件仓库", "查看插件市场的说明与使用文档"),
    PublicExample("cnb/docs", "CNB 文档仓库", "CNB 平台使用文档的公开仓库"),
)

internal fun publicRawUrl(repoPath: String, path: String): String =
    "https://cnb.cool/".toHttpUrl().newBuilder()
        .addPathSegments(repoPath)
        .addPathSegments("-/git/raw/HEAD")
        .addPathSegments(path)
        .build()
        .toString()

/**
 * 游客原生阅读：只抓白名单公开仓库的 README，使用不带凭据、不带 Cookie 的独立客户端，
 * 不会携带应用访问令牌。
 */
class PublicRepoRepository internal constructor(
    private val load: suspend (String) -> String,
) {
    constructor() : this(::fetchPublicText)

    suspend fun readme(repoPath: String): PublicReadme {
        val example = PUBLIC_EXAMPLES.firstOrNull { it.repoPath == repoPath }
            ?: throw CnbException.InvalidInput("这不是可离线阅读的公开示例仓库。")
        val url = publicRawUrl(example.repoPath, "README.md")
        val text = load(url)
        val truncated = text.length > MAX_PUBLIC_README_CHARS
        return PublicReadme(
            text = if (truncated) text.take(MAX_PUBLIC_README_CHARS) else text,
            truncated = truncated,
        )
    }
}

private const val MAX_PUBLIC_README_CHARS = 120_000

private val publicClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .callTimeout(30, TimeUnit.SECONDS)
    .followRedirects(true)
    .followSslRedirects(true)
    .build()

private suspend fun fetchPublicText(url: String): String = withContext(Dispatchers.IO) {
    require(url.startsWith("https://cnb.cool/")) { "公开示例仅支持 cnb.cool 的 HTTPS 地址" }
    val request = Request.Builder().url(url).header("Accept", "text/plain").build()
    try {
        publicClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw when (response.code) {
                    404 -> CnbException.NotFound("公开示例的 README")
                    429 -> CnbException.TooManyRequests(response.header("Retry-After")?.toLongOrNull())
                    else -> CnbException.Server(response.code, "公开示例暂时无法读取（HTTP ${response.code}）。")
                }
            }
            val source = response.body?.source()
                ?: throw CnbException.Server(response.code, "公开示例的 README 内容为空。")
            val buffer = okio.Buffer()
            while (buffer.size <= PUBLIC_README_MAX_BYTES) {
                val remaining = PUBLIC_README_MAX_BYTES + 1 - buffer.size
                val read = source.read(buffer, remaining)
                if (read == -1L) break
            }
            val truncated = buffer.size > PUBLIC_README_MAX_BYTES
            val bytes = buffer.readByteArray(minOf(buffer.size, PUBLIC_README_MAX_BYTES.toLong()))
            val text = String(bytes, Charsets.UTF_8)
            if (truncated) text + "\n\n……（内容较长，仅读取了前 ${PUBLIC_README_MAX_BYTES / 1024} KB）" else text
        }
    } catch (error: IOException) {
        throw CnbException.Network(error)
    }
}
