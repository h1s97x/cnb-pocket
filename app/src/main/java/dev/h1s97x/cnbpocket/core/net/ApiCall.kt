package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.data.model.ApiErrorBody
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * 统一的调用出口：切到 IO 线程，并把 HTTP 异常换成 [CnbException]。
 *
 * CNB 未在文档里公开限流数值，所以这里只做「错误分类 + 退避提示」，
 * 等实测到 ETag / 限流行为后再补缓存策略。
 */
suspend fun <T> cnbCall(block: suspend () -> T): T = withContext(Dispatchers.IO) {
    try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (e: HttpException) {
        throw e.toCnbException()
    } catch (e: SerializationException) {
        throw CnbException.InvalidInput("CNB 返回的数据格式与接口文档不一致，请重试或更新应用。")
    } catch (e: IOException) {
        throw CnbException.Network(e)
    }
}

private val scopePattern = Regex("""\b([a-z]+-[a-z-]+:(?:r|rw))\b""")

fun HttpException.toCnbException(): CnbException {
    val traceId = response()?.headers()?.get("X-Trace-Id")
    val retryAfter = response()?.headers()?.get("Retry-After")?.toLongOrNull()
    val body: ApiErrorBody? = runCatching {
        response()?.errorBody()?.byteStream()?.use { CnbJson.decodeFromString<ApiErrorBody>(it.readBytes().decodeToString()) }
    }.getOrNull()

    return when (code()) {
        401 -> CnbException.Unauthorized(traceId)
        403 -> CnbException.Forbidden(
            errmsg = body?.errmsg,
            requiredScope = body?.errmsg?.let { scopePattern.find(it)?.groups?.get(1)?.value },
            traceId = traceId,
            errcode = body?.errcode,
        )
        404 -> CnbException.NotFound(
            slug = response()?.raw()?.request?.url?.pathSegments?.joinToString("/").orEmpty().ifBlank { "资源" },
            traceId = traceId,
        )
        429 -> CnbException.TooManyRequests(retryAfter, traceId)
        else -> CnbException.Server(code(), body?.errmsg, traceId, body?.errcode)
    }
}
