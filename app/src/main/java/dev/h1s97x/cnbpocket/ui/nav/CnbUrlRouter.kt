package dev.h1s97x.cnbpocket.ui.nav

import dev.h1s97x.cnbpocket.ui.work.WorkType
import java.io.ByteArrayOutputStream
import java.net.URI

/** 从 CNB 链接解析出的目标：原生目的地、系统浏览器外链，或不安全链接。 */
sealed interface CnbDestination {
    data class Repo(val repo: String) : CnbDestination
    data class WorkList(val repo: String, val type: WorkType) : CnbDestination
    data class Issue(val repo: String, val number: String) : CnbDestination
    data class Pull(val repo: String, val number: String) : CnbDestination
    data class Code(val repo: String) : CnbDestination
    data class ReleaseList(val repo: String) : CnbDestination
    data class ReleaseDetail(val repo: String, val releaseId: String) : CnbDestination
    data class BuildList(val repo: String) : CnbDestination
    data class BuildDetail(val repo: String, val sn: String) : CnbDestination
    data class External(val url: String) : CnbDestination
    data object Blocked : CnbDestination
}

/**
 * 把 CNB 业务链接映射为原生路由，文档站与其他 HTTPS 链接交给系统浏览器。
 * 只接受标准 HTTPS（默认端口、无 userinfo、无控制字符/危险转义）。
 */
object CnbUrlRouter {

    /** 仅允许官方 CNB 域名用于应用内链接输入框，避免把相似域名直接交给浏览器。 */
    fun isOfficialCnbUrl(raw: String): Boolean {
        val uri = safeHttpsUri(raw) ?: return false
        return uri.host.equals("cnb.cool", ignoreCase = true) ||
            uri.host.equals("docs.cnb.cool", ignoreCase = true)
    }

    fun parse(raw: String): CnbDestination {
        val uri = safeHttpsUri(raw) ?: return CnbDestination.Blocked
        if (!uri.host.equals("cnb.cool", ignoreCase = true)) return CnbDestination.External(raw)

        val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotEmpty() }.map { decodeSegment(it) ?: return CnbDestination.Blocked }
        if (segments.isEmpty()) return CnbDestination.External(raw)

        // 已知的多级仓库路径（如插件市场仓库），优先于一般路径判断。
        if (segments == listOf("cnb", "plugins", "market")) return CnbDestination.Repo("cnb/plugins/market")

        if (segments.size < 2) return CnbDestination.External(raw)
        val repo = "${segments[0]}/${segments[1]}"
        val resource = segments.getOrNull(2)
        val action = segments.getOrNull(3)
        if (resource != "-" || action == null) {
            return if (segments.size == 2) CnbDestination.Repo(repo) else CnbDestination.External(raw)
        }
        val last = segments.getOrNull(4)
        return when (action) {
            "issues" -> when {
                last == null -> CnbDestination.WorkList(repo, WorkType.ISSUE)
                segments.size == 5 -> CnbDestination.Issue(repo, last)
                else -> CnbDestination.External(raw)
            }
            "pulls" -> when {
                last == null -> CnbDestination.WorkList(repo, WorkType.PULL)
                segments.size == 5 -> CnbDestination.Pull(repo, last)
                else -> CnbDestination.External(raw)
            }
            "tree", "blob" -> if (segments.size >= 5) CnbDestination.Code(repo) else CnbDestination.External(raw)
            "releases" -> when {
                last == null -> CnbDestination.ReleaseList(repo)
                segments.size == 5 -> CnbDestination.ReleaseDetail(repo, last)
                else -> CnbDestination.External(raw)
            }
            "build" -> when {
                segments.size == 5 && last == "logs" -> CnbDestination.BuildList(repo)
                segments.size >= 6 && last == "status" -> CnbDestination.BuildDetail(repo, segments[5])
                segments.size >= 7 && last == "logs" && segments[5] == "stage" ->
                    CnbDestination.BuildDetail(repo, segments[6])
                else -> CnbDestination.External(raw)
            }
            else -> CnbDestination.External(raw)
        }
    }

    private fun safeHttpsUri(value: String): URI? {
        if (value.isEmpty() || value.any {
                it.isWhitespace() || it.isISOControl() || it == '\\' ||
                    Character.getType(it) == Character.FORMAT.toInt()
            } ||
            Regex("%(?:0[0-9a-f]|1[0-9a-f]|7f|5c)", RegexOption.IGNORE_CASE).containsMatchIn(value)
        ) return null
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        val host = uri.host ?: return null
        return uri.takeIf {
            it.scheme.equals("https", ignoreCase = true) && it.rawUserInfo == null &&
                (it.port == -1 || it.port == 443) &&
                (it.rawAuthority.equals(host, true) || it.rawAuthority.equals("$host:443", true))
        }
    }

    private fun decodeSegment(raw: String): String? {
        val bytes = ByteArrayOutputStream()
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '%') {
                if (i + 2 >= raw.length) return null
                val hex = raw.substring(i + 1, i + 3)
                val byte = hex.toIntOrNull(16)?.toByte() ?: return null
                bytes.write(byte.toInt())
                i += 3
            } else if (c.code > 127) {
                bytes.write(c.toString().toByteArray(Charsets.UTF_8))
                i++
            } else {
                bytes.write(c.code)
                i++
            }
        }
        val decoded = runCatching { String(bytes.toByteArray(), Charsets.UTF_8) }.getOrNull() ?: return null
        return decoded.takeIf {
            it.isNotEmpty() && !it.contains('/') && !it.contains('\\') &&
                it.none { ch -> ch.isISOControl() }
        }
    }
}
