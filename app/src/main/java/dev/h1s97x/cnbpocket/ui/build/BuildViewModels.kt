package dev.h1s97x.cnbpocket.ui.build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.data.model.BuildRecord
import dev.h1s97x.cnbpocket.data.model.BuildStageResult
import dev.h1s97x.cnbpocket.data.model.BuildStatusResult
import dev.h1s97x.cnbpocket.data.model.Stage
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BuildListUiState(
    val records: UiState<List<BuildRecord>> = UiState.Loading,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
)

class BuildListViewModel(
    private val repoPath: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(BuildListUiState())
    val state = _state.asStateFlow()
    private var page = 1

    init {
        refresh()
    }

    fun refresh() {
        page = 1
        _state.update { BuildListUiState() }
        viewModelScope.launch {
            val result = runCatching { repositories.buildHistory(repoPath, 1, PAGE_SIZE) }
            _state.update {
                it.copy(
                    records = result.map { it.data }.toUiState(),
                    hasMore = result.getOrNull()?.data?.size == PAGE_SIZE,
                )
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || !current.hasMore || current.records !is UiState.Ready) return
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            val nextPage = page + 1
            val result = runCatching { repositories.buildHistory(repoPath, nextPage, PAGE_SIZE) }
            _state.update { state ->
                val existing = (state.records as? UiState.Ready)?.value.orEmpty()
                state.copy(
                    records = result.fold(
                        onSuccess = { UiState.Ready(existing + it.data) },
                        onFailure = { UiState.Ready(existing) },
                    ),
                    hasMore = result.getOrNull()?.data?.size == PAGE_SIZE,
                    loadingMore = false,
                    loadMoreError = result.exceptionOrNull()?.let(::errorMessage),
                )
            }
            if (result.isSuccess) page = nextPage
        }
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
    private val repoPath: String,
    private val sn: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(BuildDetailUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.update { BuildDetailUiState() }
        viewModelScope.launch {
            _state.update {
                it.copy(build = runCatching { repositories.buildStatus(repoPath, sn) }.toUiState())
            }
        }
    }

    fun selectStage(pipelineId: String, stage: Stage) {
        _state.update {
            it.copy(
                selectedStage = stage,
                selectedPipelineId = pipelineId,
                stageLog = UiState.Loading,
            )
        }
        viewModelScope.launch {
            _state.update {
                it.copy(
                    stageLog = runCatching {
                        repositories.stageLog(repoPath, sn, pipelineId, stage.id)
                    }.toUiState(),
                )
            }
        }
    }

    fun clearStage() {
        _state.update { it.copy(selectedStage = null, selectedPipelineId = null, stageLog = null) }
    }
}
