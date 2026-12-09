package dev.h1s97x.cnbpocket.ui.repository

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RepositoryUiState(
    val repository: UiState<RepoCard> = UiState.Loading,
)

class RepositoryDetailViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(RepositoryUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)

    init {
        refresh()
    }

    fun refresh() {
        _state.update { it.copy(repository = UiState.Loading) }
        requests.execute(
            block = { repositories.repository(session, repoPath) },
            onResult = { result -> _state.update { it.copy(repository = result.toUiState()) } },
        )
    }
}
