package dev.h1s97x.cnbpocket.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

suspend fun <T> requestResult(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    Result.failure(error)
}

class RequestExecutor(private val scope: CoroutineScope) {
    private var job: Job? = null
    private var generation = 0L

    fun <T> execute(block: suspend () -> T, onResult: (Result<T>) -> Unit) {
        job?.cancel()
        val requestGeneration = ++generation
        job = scope.launch {
            val result = requestResult(block)
            if (requestGeneration == generation) onResult(result)
        }
    }

    fun cancel() {
        generation++
        job?.cancel()
        job = null
    }
}
