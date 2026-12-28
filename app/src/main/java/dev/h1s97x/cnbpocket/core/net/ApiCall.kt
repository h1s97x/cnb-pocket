package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.core.json.CnbJson
import dev.h1s97x.cnbpocket.core.model.ApiErrorBody
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

/**
 * 在 IO 线程执行 API 调用，并将 HTTP 异常转换为 [CnbException]。
 *
 * 仅做错误分类与退避提示；CNB 未公开限流数值，暂不实现条件缓存。
 */
suspend fun <T> cnbCall(block: suspend () -> T): T = withContext(Dispatchers.IO) {
    try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (e: HttpException) {
        throw e.toCnbException()
    } catch (e: SerializationException) {
        throw CnbException.Unreadable()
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
