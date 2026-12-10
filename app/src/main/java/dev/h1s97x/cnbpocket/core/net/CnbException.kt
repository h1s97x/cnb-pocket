package dev.h1s97x.cnbpocket.core.net

/**
 * 把 HTTP 错误翻译成用户能行动的文案。
 *
 * CNB 的 403 大多是「访问令牌没勾这个授权范围」，所以 [Forbidden] 要带上 scope，
 * 引导用户去补权限，而不是只报「没权限」。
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
        errmsg ?: "令牌权限不足${requiredScope?.let { "：需要 $it" } ?: ""}，请在 CNB 的访问令牌设置里补上授权范围。",
        traceId,
        errcode,
    )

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
        CnbException("连不上 CNB：${cause.message}。检查网络或实例地址是否正确。", cause = cause)

    /** 还没发出请求就被拦下：表单填错、本地状态不对。与网络错误共用一套展示。 */
    class InvalidInput(reason: String) : CnbException(reason)

    /**
     * 服务端已响应但响应体解析不了。
     * 写入场景下请求可能已经生效，必须按「结果未知」处理，不能和 [InvalidInput] 混为一谈。
     */
    class Unreadable(traceId: String? = null) :
        CnbException("CNB 返回的数据格式与接口文档不一致，请重试或更新应用。", traceId)

    /** 供错误横幅展示的追踪号，用户报障时直接带上。 */
    val traceHint: String? get() = traceId?.let { "trace: $it" }
}

/**
 * 写请求结果未知：请求可能已经生效，不能自动重发。
 * 明确被拒（401/403/404/429、其他 4xx、本地校验）才算失败。
 */
val Throwable.isUncertainWrite: Boolean
    get() = when (this) {
        is CnbException.Network, is CnbException.Unreadable -> true
        is CnbException.Server -> httpCode !in 400..499
        is CnbException -> false
        else -> true
    }
