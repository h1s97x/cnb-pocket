package dev.h1s97x.cnbpocket.ui.build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.BuildRecord
import dev.h1s97x.cnbpocket.data.model.BuildStageResult
import dev.h1s97x.cnbpocket.data.model.BuildStatusResult
import dev.h1s97x.cnbpocket.data.model.Stage
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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
    val selectedStage: Stage? = null,
    val selectedPipelineId: String? = null,
    val stageLog: UiState<BuildStageResult>? = null,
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
    private val stageRequests = RequestExecutor(viewModelScope)

    init {
        refresh()
    }

    fun refresh() {
        stageRequests.cancel()
        _state.update { BuildDetailUiState() }
        buildRequests.execute(
            block = { repositories.buildStatus(session, repoPath, sn) },
            onResult = { result -> _state.update { it.copy(build = result.toUiState()) } },
        )
    }

    fun selectStage(pipelineId: String, stage: Stage) {
        _state.update {
            it.copy(
                selectedStage = stage,
                selectedPipelineId = pipelineId,
                stageLog = UiState.Loading,
            )
        }
        stageRequests.execute(
            block = { repositories.stageLog(session, repoPath, sn, pipelineId, stage.id) },
            onResult = { result -> _state.update { it.copy(stageLog = result.toUiState()) } },
        )
    }

    fun clearStage() {
        stageRequests.cancel()
        _state.update { it.copy(selectedStage = null, selectedPipelineId = null, stageLog = null) }
    }
}
