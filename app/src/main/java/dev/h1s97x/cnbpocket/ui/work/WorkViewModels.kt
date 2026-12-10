package dev.h1s97x.cnbpocket.ui.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.Issue
import dev.h1s97x.cnbpocket.data.model.IssueComment
import dev.h1s97x.cnbpocket.data.model.PullRequest
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class WorkType(val label: String) {
    ISSUE("Issue"),
    PULL("Pull request"),
}

enum class WorkFilter(val label: String, val apiState: String) {
    OPEN("进行中", "open"),
    CLOSED("已关闭", "closed"),
    ALL("全部", "all"),
}

sealed interface WorkEntry {
    val number: String
    val title: String

    data class IssueEntry(val issue: Issue) : WorkEntry {
        override val number get() = issue.number
        override val title get() = issue.title
    }

    data class PullEntry(val pull: PullRequest) : WorkEntry {
        override val number get() = pull.number
        override val title get() = pull.title
    }
}

data class WorkListUiState(
    val type: WorkType,
    val filter: WorkFilter = WorkFilter.OPEN,
    val entries: UiState<List<WorkEntry>> = UiState.Loading,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
)

class WorkListViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val type: WorkType,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(WorkListUiState(type = type))
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)
    private var page = 1

    init {
        refresh()
    }

    fun selectFilter(filter: WorkFilter) {
        if (filter == _state.value.filter) return
        _state.update { it.copy(filter = filter) }
        refresh()
    }

    fun refresh() {
        val filter = _state.value.filter
        page = 1
        _state.update {
            it.copy(entries = UiState.Loading, hasMore = false, loadingMore = false, loadMoreError = null)
        }
        requests.execute(
            block = { fetch(1, filter) },
            onResult = { result ->
                _state.update {
                    it.copy(
                        entries = result.toUiState(),
                        hasMore = result.getOrNull()?.size == PAGE_SIZE,
                    )
                }
            },
        )
    }

    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || !current.hasMore || current.entries !is UiState.Ready) return
        val nextPage = page + 1
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        requests.execute(
            block = { fetch(nextPage, current.filter) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.entries as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        entries = result.fold(
                            onSuccess = { UiState.Ready(existing + it) },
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

    private suspend fun fetch(page: Int, filter: WorkFilter): List<WorkEntry> =
        when (type) {
            WorkType.ISSUE -> repositories.issues(
                session = session,
                repo = repoPath,
                state = filter.apiState,
                page = page,
                pageSize = PAGE_SIZE,
            ).map { WorkEntry.IssueEntry(it) }

            WorkType.PULL -> repositories.pulls(
                session = session,
                repo = repoPath,
                state = filter.apiState,
                page = page,
                pageSize = PAGE_SIZE,
            ).map { WorkEntry.PullEntry(it) }
        }

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
    }
}

data class IssueDetailUiState(
    val issue: UiState<Issue> = UiState.Loading,
    val comments: UiState<List<IssueComment>> = UiState.Loading,
    val commentsHasMore: Boolean = false,
    val loadingMoreComments: Boolean = false,
    val loadMoreError: String? = null,
)

class IssueDetailViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val number: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(IssueDetailUiState())
    val state = _state.asStateFlow()
    private val detailRequests = RequestExecutor(viewModelScope)
    private val commentRequests = RequestExecutor(viewModelScope)
    private var commentPage = 1

    init {
        refresh()
    }

    fun refresh() {
        commentPage = 1
        _state.update { IssueDetailUiState() }
        detailRequests.execute(
            block = { repositories.issue(session, repoPath, number) },
            onResult = { result -> _state.update { it.copy(issue = result.toUiState()) } },
        )
        loadComments()
    }

    fun retryComments() {
        commentPage = 1
        _state.update { it.copy(comments = UiState.Loading, commentsHasMore = false, loadMoreError = null) }
        loadComments()
    }

    fun loadMoreComments() {
        val current = _state.value
        if (current.loadingMoreComments || !current.commentsHasMore) return
        val nextPage = commentPage + 1
        _state.update { it.copy(loadingMoreComments = true, loadMoreError = null) }
        commentRequests.execute(
            block = { repositories.issueComments(session, repoPath, number, nextPage, PAGE_SIZE) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.comments as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        comments = result.fold(
                            onSuccess = { UiState.Ready(existing + it) },
                            onFailure = { UiState.Ready(existing) },
                        ),
                        commentsHasMore = if (result.isSuccess) result.getOrNull()?.size == PAGE_SIZE else state.commentsHasMore,
                        loadingMoreComments = false,
                        loadMoreError = result.exceptionOrNull()?.let(::errorMessage),
                    )
                }
                if (result.isSuccess) commentPage = nextPage
            },
        )
    }

    private fun loadComments() {
        commentRequests.execute(
            block = { repositories.issueComments(session, repoPath, number, 1, PAGE_SIZE) },
            onResult = { result ->
                _state.update {
                    it.copy(
                        comments = result.toUiState(),
                        commentsHasMore = result.getOrNull()?.size == PAGE_SIZE,
                    )
                }
            },
        )
    }

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
    }
}
