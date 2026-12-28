package dev.h1s97x.cnbpocket.core.net

/**
 * 面向用户的可行动错误。
 *
 * CNB 403 通常表示缺少授权范围，[Forbidden] 需携带缺失 scope 以引导补权。
 */
sealed class CnbException(
    override val message: String,
    val traceId: String? = null,
    val errcode: Int? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {

    class Unauthorized(traceId: String? = null) :
        CnbException("令牌无效或已过期，请重新登录。", traceId)

    class Forbidden(
        errmsg: String?,
        val requiredScope: String?,
        traceId: String? = null,
        errcode: Int? = null,
    ) : CnbException(
        buildMessage(errmsg, requiredScope),
        traceId,
        errcode,
    ) {
        companion object {
            private fun buildMessage(errmsg: String?, explicitScope: String?): String {
                val scopes = Regex("[a-z][a-z0-9-]*:(?:r|rw)").findAll(errmsg.orEmpty())
                    .map { it.value }.toList()
                val missing = (listOfNotNull(explicitScope) + scopes).distinct()
                val scopeText = missing.ifEmpty { listOf("对应授权范围") }.joinToString("、")
                return "令牌权限不足：缺少 $scopeText。请在 CNB「个人设置 → 访问令牌」重新生成并勾选所需权限" +
                    "（核心权限：account-profile:r、account-engage:r、repo-basic-info:r）。"
            }
        }
    }

    class NotFound(val slug: String, traceId: String? = null) :
        CnbException("找不到 $slug（私有仓库需要对应授权范围）", traceId)

    class TooManyRequests(val retryAfterSeconds: Long?, traceId: String? = null) :
        CnbException("请求太频繁，${retryAfterSeconds ?: 60} 秒后再试。", traceId)

    class Server(
        val httpCode: Int,
        errmsg: String?,
        traceId: String? = null,
        errcode: Int? = null,
    ) : CnbException(errmsg ?: "服务端返回 $httpCode", traceId, errcode)

    class Network(cause: Throwable) :
        CnbException("网络不可用或连接失败，请检查网络后重试。", cause = cause)

    /** 请求发出前的本地校验失败，与网络错误共用展示方式。 */
    class InvalidInput(reason: String) : CnbException(reason)

    /** 响应解析失败；写请求可能已生效，按「结果未知」处理，不归入 [InvalidInput]。 */
    class Unreadable(traceId: String? = null) :
        CnbException("CNB 返回的数据格式与接口文档不一致，请重试或更新应用。", traceId)

    val traceHint: String? get() = traceId?.let { "trace: $it" }
}

/** 写请求结果未知，不得自动重发；仅明确拒绝（4xx 等）与本地校验属于失败。 */
val Throwable.isUncertainWrite: Boolean
    get() = when (this) {
        is CnbException.Network, is CnbException.Unreadable -> true
        is CnbException.Server -> httpCode !in 400..499
        is CnbException -> false
        else -> true
    }
