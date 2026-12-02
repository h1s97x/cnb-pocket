package dev.h1s97x.cnbpocket.ui.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.data.model.Issue
import dev.h1s97x.cnbpocket.data.model.IssueComment
import dev.h1s97x.cnbpocket.data.model.PullFile
import dev.h1s97x.cnbpocket.data.model.PullRequest
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    private val repoPath: String,
    private val type: WorkType,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(WorkListUiState(type = type))
    val state = _state.asStateFlow()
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
        page = 1
        _state.update {
            it.copy(entries = UiState.Loading, hasMore = false, loadingMore = false, loadMoreError = null)
        }
        viewModelScope.launch {
            val result = runCatching { fetch(page, _state.value.filter) }
            _state.update { current ->
                current.copy(
                    entries = result.toUiState(),
                    hasMore = result.getOrNull()?.size == PAGE_SIZE,
                )
            }
        }
    }

    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || !current.hasMore || current.entries !is UiState.Ready) return
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        viewModelScope.launch {
            val nextPage = page + 1
            val result = runCatching { fetch(nextPage, current.filter) }
            _state.update { state ->
                val existing = (state.entries as? UiState.Ready)?.value.orEmpty()
                state.copy(
                    entries = result.fold(
                        onSuccess = { UiState.Ready(existing + it) },
                        onFailure = { UiState.Ready(existing) },
                    ),
                    hasMore = result.getOrNull()?.size == PAGE_SIZE,
                    loadingMore = false,
                    loadMoreError = result.exceptionOrNull()?.let(::errorMessage),
                )
            }
            if (result.isSuccess) page = nextPage
        }
    }

    private suspend fun fetch(page: Int, filter: WorkFilter): List<WorkEntry> =
        when (type) {
            WorkType.ISSUE -> repositories.issues(
                repo = repoPath,
                state = filter.apiState,
                page = page,
                pageSize = PAGE_SIZE,
            ).map { WorkEntry.IssueEntry(it) }

            WorkType.PULL -> repositories.pulls(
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

sealed interface WorkDetail {
    data class IssueDetail(val issue: Issue) : WorkDetail
    data class PullDetail(val pull: PullRequest) : WorkDetail
}

data class WorkDetailUiState(
    val detail: UiState<WorkDetail> = UiState.Loading,
    val comments: UiState<List<IssueComment>> = UiState.Loading,
    val files: UiState<List<PullFile>> = UiState.Loading,
    val commentsHasMore: Boolean = false,
    val loadingMoreComments: Boolean = false,
    val loadMoreError: String? = null,
)

class WorkDetailViewModel(
    private val repoPath: String,
    private val type: WorkType,
    private val number: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(WorkDetailUiState())
    val state = _state.asStateFlow()
    private var commentPage = 1

    init {
        refresh()
    }

    fun refresh() {
        commentPage = 1
        _state.update { WorkDetailUiState() }
        viewModelScope.launch {
            val detail = runCatching {
                when (type) {
                    WorkType.ISSUE -> WorkDetail.IssueDetail(repositories.issue(repoPath, number))
                    WorkType.PULL -> WorkDetail.PullDetail(repositories.pull(repoPath, number))
                }
            }
            _state.update { it.copy(detail = detail.toUiState()) }
            if (detail.isSuccess) {
                loadComments(reset = true)
                if (type == WorkType.PULL) loadFiles()
            }
        }
    }

    fun retryComments() {
        commentPage = 1
        _state.update { it.copy(comments = UiState.Loading, commentsHasMore = false, loadMoreError = null) }
        loadComments(reset = true)
    }

    fun retryFiles() {
        _state.update { it.copy(files = UiState.Loading) }
        loadFiles()
    }

    fun loadMoreComments() {
        val current = _state.value
        if (current.loadingMoreComments || !current.commentsHasMore) return
        _state.update { it.copy(loadingMoreComments = true, loadMoreError = null) }
        viewModelScope.launch {
            val nextPage = commentPage + 1
            val result = runCatching { fetchComments(nextPage) }
            _state.update { state ->
                val existing = (state.comments as? UiState.Ready)?.value.orEmpty()
                state.copy(
                    comments = result.fold(
                        onSuccess = { UiState.Ready(existing + it) },
                        onFailure = { UiState.Ready(existing) },
                    ),
                    commentsHasMore = result.getOrNull()?.size == PAGE_SIZE,
                    loadingMoreComments = false,
                    loadMoreError = result.exceptionOrNull()?.let(::errorMessage),
                )
            }
            if (result.isSuccess) commentPage = nextPage
        }
    }

    private fun loadComments(reset: Boolean) {
        if (!reset) return
        viewModelScope.launch {
            val result = runCatching { fetchComments(1) }
            _state.update {
                it.copy(
                    comments = result.toUiState(),
                    commentsHasMore = result.getOrNull()?.size == PAGE_SIZE,
                )
            }
        }
    }

    private fun loadFiles() {
        viewModelScope.launch {
            _state.update {
                it.copy(files = runCatching { repositories.pullFiles(repoPath, number) }.toUiState())
            }
        }
    }

    private suspend fun fetchComments(page: Int): List<IssueComment> =
        when (type) {
            WorkType.ISSUE -> repositories.issueComments(repoPath, number, page, PAGE_SIZE)
            WorkType.PULL -> repositories.pullComments(repoPath, number, page, PAGE_SIZE)
        }

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
    }
}
