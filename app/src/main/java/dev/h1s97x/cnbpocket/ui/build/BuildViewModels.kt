package dev.h1s97x.cnbpocket.ui.build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.BuildRecord
import dev.h1s97x.cnbpocket.core.model.BuildStageResult
import dev.h1s97x.cnbpocket.core.model.BuildStatusResult
import dev.h1s97x.cnbpocket.core.model.Stage
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.requestResult
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class BuildListUiState(
    val records: UiState<List<BuildRecord>> = UiState.Loading,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
)

class BuildListViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(BuildListUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)
    private var page = 1

    init {
        refresh()
    }

    fun refresh() {
        page = 1
        _state.update { BuildListUiState() }
        requests.execute(
            block = { repositories.buildHistory(session, repoPath, 1, PAGE_SIZE) },
            onResult = { result ->
                _state.update {
                    it.copy(
                        records = result.map { it.data }.toUiState(),
                        hasMore = result.getOrNull()?.data?.size == PAGE_SIZE,
                    )
                }
            },
        )
    }

    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || !current.hasMore || current.records !is UiState.Ready) return
        val nextPage = page + 1
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        requests.execute(
            block = { repositories.buildHistory(session, repoPath, nextPage, PAGE_SIZE) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.records as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        records = result.fold(
                            onSuccess = { UiState.Ready(existing + it.data) },
                            onFailure = { UiState.Ready(existing) },
                        ),
                        hasMore = if (result.isSuccess) result.getOrNull()?.data?.size == PAGE_SIZE else state.hasMore,
                        loadingMore = false,
                        loadMoreError = result.exceptionOrNull()?.let(::errorMessage),
                    )
                }
                if (result.isSuccess) page = nextPage
            },
        )
    }

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
    }
}

data class BuildDetailUiState(
    val build: UiState<BuildStatusResult> = UiState.Loading,
    val record: BuildRecord? = null,
    val selectedStage: Stage? = null,
    val selectedPipelineId: String? = null,
    val stageLog: UiState<BuildStageResult>? = null,
    val logQuery: String = "",
    val polling: Boolean = false,
    val pollNote: String? = null,
)

class BuildDetailViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val sn: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(BuildDetailUiState())
    val state = _state.asStateFlow()
    private val buildRequests = RequestExecutor(viewModelScope)
    private val recordRequests = RequestExecutor(viewModelScope)
    private val stageRequests = RequestExecutor(viewModelScope)
    private var pollJob: Job? = null
    private var foreground = false
    private var pollDelay = POLL_INTERVAL_MS

    init {
        refresh()
    }

    fun refresh() {
        stageRequests.cancel()
        stopPolling()
        _state.value = BuildDetailUiState()
        recordRequests.execute(
            block = { repositories.buildRecord(session, repoPath, sn) },
            onResult = { result -> _state.update { it.copy(record = result.getOrNull()) } },
        )
        buildRequests.execute(
            block = { repositories.buildStatus(session, repoPath, sn) },
            onResult = { result ->
                _state.update { it.copy(build = result.toUiState()) }
                if (foreground) startPolling()
            },
        )
    }

    fun onForeground() {
        foreground = true
        startPolling()
    }

    fun onBackground() {
        foreground = false
        stopPolling()
        _state.update { it.copy(polling = false) }
    }

    fun selectStage(pipelineId: String, stage: Stage) {
        _state.update {
            it.copy(
                selectedStage = stage,
                selectedPipelineId = pipelineId,
                stageLog = UiState.Loading,
                logQuery = "",
            )
        }
        stageRequests.execute(
            block = { repositories.stageLog(session, repoPath, sn, pipelineId, stage.id) },
            onResult = { result -> _state.update { it.copy(stageLog = result.toUiState()) } },
        )
    }

    fun clearStage() {
        stageRequests.cancel()
        _state.update { it.copy(selectedStage = null, selectedPipelineId = null, stageLog = null, logQuery = "") }
    }

    fun onLogQueryChange(query: String) {
        _state.update { it.copy(logQuery = query) }
    }

    /** 选中第一个失败阶段并加载它的日志；没有失败阶段时返回 false。 */
    fun locateFailure(): Boolean {
        val build = (_state.value.build as? UiState.Ready)?.value ?: return false
        val hit = build.pipelinesStatus.entries.firstNotNullOfOrNull { (key, pipeline) ->
            pipeline.stages.firstOrNull { it.status.lowercase() in FAILURE_STATUSES }
                ?.let { pipeline.id.ifBlank { key } to it }
        } ?: return false
        selectStage(hit.first, hit.second)
        return true
    }

    /**
     * 只在前台轮询：进入后台立刻停，避免退到后台还在刷接口。
     * 429 时按退避拉长间隔，总时长封顶，超时后交给用户手动刷新。
     */
    private fun startPolling() {
        if (pollJob?.isActive == true) return
        val current = _state.value.build
        if (current !is UiState.Ready) return
        if (current.value.status.lowercase() in TERMINAL_STATUSES) return
        pollJob = viewModelScope.launch {
            _state.update { it.copy(polling = true, pollNote = null) }
            var elapsed = 0L
            var settled = false
            while (isActive && elapsed < MAX_POLL_MS) {
                delay(pollDelay)
                elapsed += pollDelay
                val result = requestResult { repositories.buildStatus(session, repoPath, sn) }
                val error = result.exceptionOrNull()
                if (error is CnbException.TooManyRequests) {
                    pollDelay = (pollDelay * 2).coerceAtMost(MAX_POLL_DELAY_MS)
                    _state.update { it.copy(pollNote = error.message) }
                    continue
                }
                val build = result.getOrNull()
                if (build == null) {
                    _state.update { it.copy(pollNote = message(error)) }
                    settled = true
                    break
                }
                pollDelay = POLL_INTERVAL_MS
                _state.update { it.copy(build = UiState.Ready(build), pollNote = null) }
                if (build.status.lowercase() in TERMINAL_STATUSES) {
                    settled = true
                    break
                }
            }
            _state.update {
                it.copy(
                    polling = false,
                    pollNote = if (settled) {
                        it.pollNote
                    } else {
                        "自动跟踪超过 ${MAX_POLL_MS / 60_000} 分钟，已停止，需要时手动刷新。"
                    },
                )
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun message(error: Throwable?): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val POLL_INTERVAL_MS = 5_000L
        const val MAX_POLL_DELAY_MS = 60_000L
        const val MAX_POLL_MS = 10 * 60_000L
        val TERMINAL_STATUSES = setOf("success", "error", "cancel", "skipped")
        val FAILURE_STATUSES = setOf("error")
    }
}
