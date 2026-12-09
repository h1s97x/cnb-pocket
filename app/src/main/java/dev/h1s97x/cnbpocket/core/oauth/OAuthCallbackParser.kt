package dev.h1s97x.cnbpocket.core.oauth

import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest

data class OAuthCallback(
    val code: String,
    val state: String,
)

object OAuthCallbackParser {
    fun parse(callback: String, expectedState: String): Result<OAuthCallback> = runCatching {
        val uri = URI(callback)
        require(uri.scheme.equals("cnbpocket", ignoreCase = true)) { "不是 CNB Pocket 的授权回调" }
        require(uri.host.equals("oauth", ignoreCase = true) && uri.port == -1) { "授权回调地址无效" }
        require(uri.path == "/callback" && uri.fragment == null) { "授权回调路径无效" }
        val params = parseQuery(uri.rawQuery)
        val state = params["state"] ?: throw IllegalArgumentException("授权回调缺少 state，请重新登录")
        require(MessageDigest.isEqual(state.toByteArray(), expectedState.toByteArray())) {
            "授权状态校验失败，请重新登录"
        }
        params["error"]?.let { throw IllegalArgumentException(params["error_description"] ?: "CNB 拒绝了本次授权") }
        val code = params["code"]?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("授权回调缺少 code，请重新登录")
        OAuthCallback(code, state)
    }

    private fun parseQuery(query: String?): Map<String, String> {
        if (query.isNullOrBlank()) return emptyMap()
        return query.split('&').associate { pair ->
            val parts = pair.split('=', limit = 2)
            val key = URLDecoder.decode(parts[0], "UTF-8")
            val value = parts.getOrNull(1)?.let { URLDecoder.decode(it, "UTF-8") }.orEmpty()
            key to value
        }
    }
}
