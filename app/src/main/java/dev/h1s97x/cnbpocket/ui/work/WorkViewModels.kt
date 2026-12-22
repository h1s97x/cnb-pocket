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
    val refreshing: Boolean = false,
    val refreshError: String? = null,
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
        refresh(reset = true)
    }

    fun refresh() = refresh(reset = false)

    private fun refresh(reset: Boolean) {
        val filter = _state.value.filter
        val keepContent = !reset && _state.value.entries is UiState.Ready
        page = 1
        _state.update {
            it.copy(
                entries = if (keepContent) it.entries else UiState.Loading,
                hasMore = if (keepContent) it.hasMore else false,
                loadingMore = false,
                loadMoreError = null,
                refreshing = keepContent,
                refreshError = null,
            )
        }
        requests.execute(
            block = { fetch(1, filter) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { items ->
                            val deduped = items.distinctBy { it.number }
                            state.copy(
                                entries = UiState.Ready(deduped),
                                hasMore = items.size == PAGE_SIZE,
                                refreshing = false,
                                refreshError = null,
                            )
                        },
                        onFailure = { error ->
                            if (keepContent && state.entries is UiState.Ready) {
                                state.copy(refreshing = false, refreshError = errorMessage(error))
                            } else {
                                state.copy(
                                    entries = UiState.Failed(error as? CnbException ?: CnbException.Network(error)),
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
        if (current.refreshing || current.loadingMore || !current.hasMore || current.entries !is UiState.Ready) return
        val nextPage = page + 1
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        requests.execute(
            block = { fetch(nextPage, current.filter) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.entries as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        entries = result.fold(
                            onSuccess = { UiState.Ready((existing + it).distinctBy { entry -> entry.number }) },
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
    val refreshError: String? = null,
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
        val current = _state.value
        val keepIssue = current.issue is UiState.Ready
        val keepComments = current.comments is UiState.Ready
        _state.update {
            it.copy(
                issue = if (keepIssue) it.issue else UiState.Loading,
                comments = if (keepComments) it.comments else UiState.Loading,
                commentsHasMore = if (keepComments) it.commentsHasMore else false,
                loadingMoreComments = false,
                loadMoreError = null,
                refreshError = null,
            )
        }
        detailRequests.execute(
            block = { repositories.issue(session, repoPath, number) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { issue -> state.copy(issue = UiState.Ready(issue)) },
                        onFailure = { error ->
                            if (keepIssue && state.issue is UiState.Ready) {
                                state.copy(refreshError = state.refreshError ?: errorMessage(error))
                            } else {
                                state.copy(issue = UiState.Failed(error as? CnbException ?: CnbException.Network(error)))
                            }
                        },
                    )
                }
            },
        )
        loadComments(keepExisting = keepComments)
    }

    fun retryComments() {
        commentPage = 1
        _state.update {
            it.copy(
                comments = UiState.Loading,
                commentsHasMore = false,
                loadMoreError = null,
                refreshError = null,
            )
        }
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
                            onSuccess = { UiState.Ready((existing + it).distinctBy { comment -> comment.id }) },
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

    private fun loadComments(keepExisting: Boolean = false) {
        commentRequests.execute(
            block = { repositories.issueComments(session, repoPath, number, 1, PAGE_SIZE) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { comments ->
                            state.copy(
                                comments = UiState.Ready(comments.distinctBy { it.id }),
                                commentsHasMore = comments.size == PAGE_SIZE,
                            )
                        },
                        onFailure = { error ->
                            if (keepExisting && state.comments is UiState.Ready) {
                                state.copy(refreshError = state.refreshError ?: errorMessage(error))
                            } else {
                                state.copy(
                                    comments = UiState.Failed(error as? CnbException ?: CnbException.Network(error)),
                                    commentsHasMore = false,
                                )
                            }
                        },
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
