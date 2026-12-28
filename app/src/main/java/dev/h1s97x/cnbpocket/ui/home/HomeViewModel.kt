package dev.h1s97x.cnbpocket.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.core.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class RepoScope(val label: String, val apiRole: String?) {
    OWNER("我拥有的", "Owner"),
    GUEST("我参与的", "Guest"),
    STAR("已 Star", null),
}

data class HomeUiState(
    val account: CnbUser? = null,
    val accountLoading: Boolean = true,
    val accountError: CnbException? = null,
    val scope: RepoScope = RepoScope.OWNER,
    val query: String = "",
    val repos: UiState<List<RepoCard>> = UiState.Loading,
    val hasMore: Boolean = false,
    val refreshing: Boolean = false,
    val refreshError: CnbException? = null,
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
)

class HomeViewModel(
    private val session: CnbSession,
    private val auth: AuthRepository,
    private val feed: FeedRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state = _state.asStateFlow()
    private val accountRequests = RequestExecutor(viewModelScope)
    private val repoRequests = RequestExecutor(viewModelScope)
    private var page = 1

    init {
        loadAccount()
        loadRepos()
    }

    fun loadAccount() {
        _state.update { it.copy(accountLoading = true, accountError = null) }
        accountRequests.execute(
            block = { auth.currentUser().getOrThrow() },
            onResult = { result ->
                _state.update {
                    it.copy(
                        account = result.getOrNull() ?: it.account,
                        accountLoading = false,
                        accountError = result.exceptionOrNull()?.let { error ->
                            error as? CnbException ?: CnbException.Network(error)
                        },
                    )
                }
            },
        )
    }

    fun selectScope(scope: RepoScope) {
        if (scope == _state.value.scope) return
        repoRequests.cancel()
        _state.update {
            it.copy(
                scope = scope,
                query = if (scope == RepoScope.STAR) "" else it.query,
                repos = UiState.Loading,
                hasMore = false,
                refreshing = false,
                refreshError = null,
                loadingMore = false,
                loadMoreError = null,
            )
        }
        loadRepos(reset = true)
    }

    /** 搜索仅作用于服务端支持的仓库范围；Star 列表无搜索接口。 */
    fun onQueryChange(query: String) {
        if (_state.value.scope == RepoScope.STAR) return
        if (query == _state.value.query) return
        repoRequests.cancel()
        _state.update {
            it.copy(
                query = query,
                repos = UiState.Loading,
                hasMore = false,
                refreshing = false,
                refreshError = null,
                loadingMore = false,
                loadMoreError = null,
            )
        }
        loadRepos(debounce = true, reset = true)
    }

    fun refresh() {
        loadAccount()
        loadRepos()
    }

    fun loadMore() {
        val current = _state.value
        if (current.refreshing || current.loadingMore || !current.hasMore || current.repos !is UiState.Ready) return
        val nextPage = page + 1
        val existing = current.repos.value
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        repoRequests.execute(
            block = { fetchRepos(nextPage, current.scope, current.query) },
            onResult = { result ->
                if (result.isSuccess) page = nextPage
                _state.update { state ->
                    state.copy(
                        repos = result.fold(
                            onSuccess = { UiState.Ready((existing + it).distinctBy(RepoCard::path)) },
                            onFailure = { current.repos },
                        ),
                        hasMore = if (result.isSuccess) result.getOrNull()?.size == PAGE_SIZE else state.hasMore,
                        loadingMore = false,
                        loadMoreError = result.exceptionOrNull()?.let(::errorMessage),
                    )
                }
            },
        )
    }

    private fun loadRepos(debounce: Boolean = false, reset: Boolean = false) {
        val current = _state.value
        val keepContent = !reset && current.repos is UiState.Ready
        repoRequests.cancel()
        if (!keepContent) page = 1
        _state.update {
            it.copy(
                repos = if (keepContent) it.repos else UiState.Loading,
                hasMore = keepContent && it.hasMore,
                refreshing = keepContent,
                refreshError = null,
                loadingMore = false,
                loadMoreError = null,
            )
        }
        repoRequests.execute(
            block = {
                if (debounce) delay(SEARCH_DEBOUNCE_MS)
                fetchRepos(1, current.scope, current.query)
            },
            onResult = { result ->
                if (result.isSuccess) page = 1
                _state.update {
                    it.copy(
                        repos = if (keepContent && result.isFailure) it.repos else result.toUiState(),
                        hasMore = if (keepContent && result.isFailure) it.hasMore else result.getOrNull()?.size == PAGE_SIZE,
                        refreshing = false,
                        refreshError = if (keepContent) result.exceptionOrNull()?.let { error ->
                            error as? CnbException ?: CnbException.Network(error)
                        } else null,
                    )
                }
            },
        )
    }

    private suspend fun fetchRepos(page: Int, scope: RepoScope, query: String): List<RepoCard> =
        when (scope) {
            RepoScope.STAR -> feed.starredRepos(session, page = page, pageSize = PAGE_SIZE)
            else -> feed.myRepos(
                session = session,
                page = page,
                pageSize = PAGE_SIZE,
                search = query.trim().takeIf { it.isNotEmpty() },
                role = scope.apiRole ?: "Owner",
            )
        }

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
        const val SEARCH_DEBOUNCE_MS = 350L
    }
}
