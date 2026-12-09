package dev.h1s97x.cnbpocket.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.CnbUser
import dev.h1s97x.cnbpocket.data.model.RankResult
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class HomeTab { MINE, RANK }

data class HomeUiState(
    val tab: HomeTab = HomeTab.MINE,
    val period: FeedRepository.RankPeriod = FeedRepository.RankPeriod.DAILY,
    val account: CnbUser? = null,
    val repos: UiState<List<RepoCard>> = UiState.Loading,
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

    fun refresh() {
        loadAccount()
        loadRepos()
        if (_state.value.tab == HomeTab.RANK) loadRank()
    }

    private fun loadRepos() {
        _state.update { it.copy(repos = UiState.Loading) }
        repoRequests.execute(
            block = { feed.myRepos(session) },
            onResult = { result -> _state.update { it.copy(repos = result.toUiState()) } },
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
}
