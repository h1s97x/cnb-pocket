package dev.h1s97x.cnbpocket.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.data.model.CnbUser
import dev.h1s97x.cnbpocket.data.model.RankResult
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomeTab { MINE, RANK }

data class HomeUiState(
    val tab: HomeTab = HomeTab.MINE,
    val period: FeedRepository.RankPeriod = FeedRepository.RankPeriod.DAILY,
    val account: CnbUser? = null,
    val repos: UiState<List<RepoCard>> = UiState.Loading,
    val ranks: UiState<RankResult> = UiState.Loading,
)

class HomeViewModel(
    private val auth: AuthRepository,
    private val feed: FeedRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state = _state.asStateFlow()

    init {
        loadAccount()
        loadRepos()
    }

    /** 顶部标题显示当前账号，读不到也不影响列表浏览。 */
    private fun loadAccount() {
        viewModelScope.launch {
            _state.update { it.copy(account = auth.currentUser().getOrNull()) }
        }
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
        loadRepos()
        if (_state.value.tab == HomeTab.RANK) loadRank()
    }

    private fun loadRepos() {
        _state.update { it.copy(repos = UiState.Loading) }
        viewModelScope.launch {
            _state.update {
                it.copy(repos = runCatching { feed.myRepos() }.toUiState())
            }
        }
    }

    private fun loadRank() {
        val period = _state.value.period
        _state.update { it.copy(ranks = UiState.Loading) }
        viewModelScope.launch {
            _state.update {
                it.copy(ranks = runCatching { feed.rank(period) }.toUiState())
            }
        }
    }
}
