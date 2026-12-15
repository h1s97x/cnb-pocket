package dev.h1s97x.cnbpocket.core.oauth

import java.net.URI
import java.net.URLDecoder
import java.security.MessageDigest

data class OAuthCallback(
    val code: String,
    val state: String,
)

class OAuthCallbackException(
    message: String,
    val consumePending: Boolean,
) : IllegalArgumentException(message)

object OAuthCallbackParser {
    fun parse(callback: String, expectedState: String): Result<OAuthCallback> = runCatching {
        val uri = URI(callback)
        if (!uri.scheme.equals("cnbpocket", ignoreCase = true)) {
            throw OAuthCallbackException("不是 CNB Pocket 的授权回调", consumePending = false)
        }
        if (!uri.host.equals("oauth", ignoreCase = true) || uri.port != -1) {
            throw OAuthCallbackException("授权回调地址无效", consumePending = false)
        }
        if (uri.path != "/callback" || uri.fragment != null) {
            throw OAuthCallbackException("授权回调路径无效", consumePending = false)
        }
        val params = parseQuery(uri.rawQuery)
        val state = params["state"]
            ?: throw OAuthCallbackException("授权回调缺少 state，请重新登录", consumePending = false)
        if (!MessageDigest.isEqual(state.toByteArray(), expectedState.toByteArray())) {
            throw OAuthCallbackException("授权状态校验失败，请重新登录", consumePending = false)
        }
        params["error"]?.let { error ->
            val message = if (error == "access_denied") {
                "你已取消 CNB 授权，可重新发起登录。"
            } else {
                params["error_description"] ?: "CNB 拒绝了本次授权"
            }
            throw OAuthCallbackException(message, consumePending = true)
        }
        val code = params["code"]?.takeIf { it.isNotBlank() }
            ?: throw OAuthCallbackException("授权回调缺少 code，请重新登录", consumePending = true)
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
