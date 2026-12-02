package dev.h1s97x.cnbpocket.ui.repository

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RepositoryUiState(
    val repository: UiState<RepoCard> = UiState.Loading,
)

class RepositoryDetailViewModel(
    private val repoPath: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(RepositoryUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.update { it.copy(repository = UiState.Loading) }
        viewModelScope.launch {
            _state.update {
                it.copy(repository = runCatching { repositories.repository(repoPath) }.toUiState())
            }
        }
    }
}
