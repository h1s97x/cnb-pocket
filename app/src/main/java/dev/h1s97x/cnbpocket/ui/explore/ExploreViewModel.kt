package dev.h1s97x.cnbpocket.ui.explore

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.RankResult
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ExploreUiState(
    val period: FeedRepository.RankPeriod = FeedRepository.RankPeriod.DAILY,
    val language: String? = null,
    val languages: UiState<List<String>> = UiState.Loading,
    val ranks: UiState<RankResult> = UiState.Loading,
)

class ExploreViewModel(
    private val session: CnbSession,
    private val feed: FeedRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ExploreUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)
    private val languageRequests = RequestExecutor(viewModelScope)

    init {
        loadLanguages()
        loadRanks()
    }

    fun selectPeriod(period: FeedRepository.RankPeriod) {
        if (period == _state.value.period) return
        _state.update { it.copy(period = period, language = null) }
        loadLanguages()
        loadRanks()
    }

    fun selectLanguage(language: String?) {
        if (language == _state.value.language) return
        _state.update { it.copy(language = language) }
        loadRanks()
    }

    fun refresh() {
        loadLanguages()
        loadRanks()
    }

    fun retryLanguages() = loadLanguages()

    private fun loadRanks() {
        val period = _state.value.period
        val language = _state.value.language
        _state.update { it.copy(ranks = UiState.Loading) }
        requests.execute(
            block = { feed.rank(session, period, language = language) },
            onResult = { result -> _state.update { it.copy(ranks = result.toUiState()) } },
        )
    }

    private fun loadLanguages() {
        val period = _state.value.period
        _state.update { it.copy(languages = UiState.Loading) }
        languageRequests.execute(
            block = {
                feed.rankLanguages(session, period).languages
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
            },
            onResult = { result ->
                val list = result.getOrNull()
                var resetLanguage = false
                _state.update { state ->
                    val newLanguage = when {
                        list == null -> state.language
                        state.language != null && state.language !in list -> {
                            resetLanguage = true
                            null
                        }
                        else -> state.language
                    }
                    state.copy(languages = result.toUiState(), language = newLanguage)
                }
                if (resetLanguage) loadRanks()
            },
        )
    }
}
