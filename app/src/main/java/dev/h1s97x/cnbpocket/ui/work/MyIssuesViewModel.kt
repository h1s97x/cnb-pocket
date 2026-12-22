package dev.h1s97x.cnbpocket.ui.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.Issue
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class MyIssueFilter(val label: String, val apiFilter: String) {
    ASSIGNED("分配给我", "assigned"),
    CREATED("我创建的", "created"),
}

data class MyIssuesUiState(
    val filter: MyIssueFilter = MyIssueFilter.ASSIGNED,
    val workFilter: WorkFilter = WorkFilter.OPEN,
    val issues: UiState<List<Issue>> = UiState.Loading,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
    val refreshing: Boolean = false,
    val refreshError: String? = null,
)

class MyIssuesViewModel(
    private val session: CnbSession,
    private val repositories: RepoRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(MyIssuesUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)
    private var page = 1

    init {
        refresh()
    }

    fun selectFilter(filter: MyIssueFilter) {
        if (filter == _state.value.filter) return
        _state.update { it.copy(filter = filter) }
        refresh(reset = true)
    }

    fun selectWorkFilter(filter: WorkFilter) {
        if (filter == _state.value.workFilter) return
        _state.update { it.copy(workFilter = filter) }
        refresh(reset = true)
    }

    fun refresh() = refresh(reset = false)

    private fun refresh(reset: Boolean) {
        val current = _state.value
        val keepContent = !reset && current.issues is UiState.Ready
        page = 1
        _state.update {
            it.copy(
                issues = if (keepContent) it.issues else UiState.Loading,
                hasMore = if (keepContent) it.hasMore else false,
                loadingMore = false,
                loadMoreError = null,
                refreshing = keepContent,
                refreshError = null,
            )
        }
        requests.execute(
            block = { fetch(1, current.filter, current.workFilter) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { issues ->
                            state.copy(
                                issues = UiState.Ready(issues.distinctBy { it.number }),
                                hasMore = issues.size == PAGE_SIZE,
                                refreshing = false,
                                refreshError = null,
                            )
                        },
                        onFailure = { error ->
                            if (keepContent && state.issues is UiState.Ready) {
                                state.copy(refreshing = false, refreshError = errorMessage(error))
                            } else {
                                state.copy(
                                    issues = UiState.Failed(error as? CnbException ?: CnbException.Network(error)),
                                    hasMore = false,
                                    refreshing = false,
                                    refreshError = null,
                                )
                            }
                        },
                    )
                }
            },
        )
    }

    fun loadMore() {
        val current = _state.value
        if (current.refreshing || current.loadingMore || !current.hasMore || current.issues !is UiState.Ready) return
        val nextPage = page + 1
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        requests.execute(
            block = { fetch(nextPage, current.filter, current.workFilter) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.issues as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        issues = result.fold(
                            onSuccess = { UiState.Ready((existing + it).distinctBy { issue -> issue.number }) },
                            onFailure = { UiState.Ready(existing) },
                        ),
                        hasMore = if (result.isSuccess) result.getOrNull()?.size == PAGE_SIZE else state.hasMore,
                        loadingMore = false,
                        loadMoreError = result.exceptionOrNull()?.let(::errorMessage),
                    )
                }
                if (result.isSuccess) page = nextPage
            },
        )
    }

    private suspend fun fetch(page: Int, filter: MyIssueFilter, workFilter: WorkFilter): List<Issue> =
        repositories.myIssues(
            session = session,
            filter = filter.apiFilter,
            state = workFilter.apiState,
            page = page,
            pageSize = PAGE_SIZE,
        )

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
    }
}
