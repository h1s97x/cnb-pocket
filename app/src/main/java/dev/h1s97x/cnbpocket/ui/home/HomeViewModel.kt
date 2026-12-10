package dev.h1s97x.cnbpocket.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.CnbUser
import dev.h1s97x.cnbpocket.data.model.RankResult
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class HomeTab { MINE, RANK }

enum class RepoScope(val label: String, val apiRole: String?) {
    OWNER("我拥有的", "Owner"),
    GUEST("我参与的", "Guest"),
    STAR("已 Star", null),
}

data class HomeUiState(
    val tab: HomeTab = HomeTab.MINE,
    val period: FeedRepository.RankPeriod = FeedRepository.RankPeriod.DAILY,
    val account: CnbUser? = null,
    val scope: RepoScope = RepoScope.OWNER,
    val query: String = "",
    val repos: UiState<List<RepoCard>> = UiState.Loading,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val loadMoreError: String? = null,
    val ranks: UiState<RankResult> = UiState.Loading,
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
    private val rankRequests = RequestExecutor(viewModelScope)
    private var page = 1

    init {
        loadAccount()
        loadRepos()
    }

    private fun loadAccount() {
        accountRequests.execute(
            block = { auth.currentUser().getOrThrow() },
            onResult = { result -> _state.update { it.copy(account = result.getOrNull()) } },
        )
    }

    fun selectTab(tab: HomeTab) {
        _state.update { it.copy(tab = tab) }
        if (tab == HomeTab.RANK && _state.value.ranks is UiState.Loading) loadRank()
    }

    fun selectPeriod(period: FeedRepository.RankPeriod) {
        _state.update { it.copy(period = period) }
        loadRank()
    }

    fun selectScope(scope: RepoScope) {
        if (scope == _state.value.scope) return
        _state.update { it.copy(scope = scope, query = if (scope == RepoScope.STAR) "" else it.query) }
        loadRepos(reset = true)
    }

    /** 搜索只在服务端支持的范围内生效；Star 列表没有搜索接口。 */
    fun onQueryChange(query: String) {
        if (_state.value.scope == RepoScope.STAR) return
        if (query == _state.value.query) return
        _state.update { it.copy(query = query) }
        loadRepos(debounce = true)
    }

    fun refresh() {
        loadAccount()
        loadRepos()
        if (_state.value.tab == HomeTab.RANK) loadRank()
    }

    fun loadMore() {
        val current = _state.value
        if (current.loadingMore || !current.hasMore || current.repos !is UiState.Ready) return
        val nextPage = page + 1
        _state.update { it.copy(loadingMore = true, loadMoreError = null) }
        repoRequests.execute(
            block = { fetchRepos(nextPage, current.scope, current.query) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.repos as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        repos = result.fold(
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

    private fun loadRepos(debounce: Boolean = false, reset: Boolean = false) {
        val current = _state.value
        page = 1
        _state.update {
            it.copy(
                repos = if (reset || it.repos !is UiState.Ready) UiState.Loading else it.repos,
                hasMore = false,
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
                _state.update {
                    it.copy(
                        repos = result.toUiState(),
                        hasMore = result.getOrNull()?.size == PAGE_SIZE,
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

    private fun loadRank() {
        val period = _state.value.period
        _state.update { it.copy(ranks = UiState.Loading) }
        rankRequests.execute(
            block = { feed.rank(session, period) },
            onResult = { result -> _state.update { it.copy(ranks = result.toUiState()) } },
        )
    }

    private fun errorMessage(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
        const val SEARCH_DEBOUNCE_MS = 350L
    }
}
