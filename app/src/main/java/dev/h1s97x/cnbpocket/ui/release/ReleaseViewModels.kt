package dev.h1s97x.cnbpocket.ui.release

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.Release
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ReleaseListUiState(
    val releases: UiState<List<Release>> = UiState.Loading,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
    val refreshing: Boolean = false,
    val refreshError: String? = null,
)

class ReleaseListViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ReleaseListUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)
    private var page = 1

    init {
        refresh()
    }

    fun refresh() {
        val keepContent = _state.value.releases is UiState.Ready
        page = 1
        _state.update { current ->
            current.copy(
                releases = if (keepContent) current.releases else UiState.Loading,
                refreshing = true,
                refreshError = null,
                loadMoreError = null,
            )
        }
        requests.execute(
            block = { repositories.releases(session, repoPath, 1, PAGE_SIZE) },
            onResult = { result ->
                _state.update { current ->
                    result.fold(
                        onSuccess = { list ->
                            current.copy(
                                releases = UiState.Ready(list.distinctBy { it.id }),
                                hasMore = list.size == PAGE_SIZE,
                                refreshing = false,
                                refreshError = null,
                            )
                        },
                        onFailure = { error ->
                            if (keepContent && current.releases is UiState.Ready) {
                                current.copy(
                                    refreshing = false,
                                    refreshError = errorMessage(error),
                                )
                            } else {
                                current.copy(
                                    releases = result.toUiState(),
                                    hasMore = false,
                                    refreshing = false,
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
        if (current.refreshing || current.loadingMore || !current.hasMore || current.releases !is UiState.Ready) return
        val nextPage = page + 1
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        requests.execute(
            block = { repositories.releases(session, repoPath, nextPage, PAGE_SIZE) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.releases as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        releases = result.fold(
                            onSuccess = { pageItems ->
                                UiState.Ready((existing + pageItems).distinctBy { it.id })
                            },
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

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
    }
}

data class ReleaseDetailUiState(
    val release: UiState<Release> = UiState.Loading,
    val refreshError: String? = null,
)

/** 下载由 DownloadManager 管，这里只负责 Release 本身。 */
class ReleaseDetailViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val releaseId: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ReleaseDetailUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)

    init {
        refresh()
    }

    fun refresh() {
        val keepContent = _state.value.release is UiState.Ready
        _state.update { current ->
            current.copy(
                release = if (keepContent) current.release else UiState.Loading,
                refreshError = null,
            )
        }
        requests.execute(
            block = { repositories.release(session, repoPath, releaseId) },
            onResult = { result ->
                _state.update { current ->
                    if (result.isSuccess) {
                        current.copy(release = UiState.Ready(result.getOrThrow()), refreshError = null)
                    } else {
                        val error = result.exceptionOrNull()
                        if (keepContent && current.release is UiState.Ready) {
                            current.copy(refreshError = error?.let(::errorMessage))
                        } else {
                            current.copy(release = result.toUiState(), refreshError = null)
                        }
                    }
                }
            },
        )
    }

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"
}
