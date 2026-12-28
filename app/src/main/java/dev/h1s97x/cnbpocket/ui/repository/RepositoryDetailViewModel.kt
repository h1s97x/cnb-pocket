package dev.h1s97x.cnbpocket.ui.repository

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.RepoCard
import dev.h1s97x.cnbpocket.core.model.RepoReadme
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RepositoryUiState(
    val repository: UiState<RepoCard> = UiState.Loading,
    val readme: UiState<RepoReadme> = UiState.Loading,
    val refreshingRepository: Boolean = false,
    val repositoryRefreshError: CnbException? = null,
    val refreshingReadme: Boolean = false,
    val readmeRefreshError: CnbException? = null,
)

class RepositoryDetailViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val repositories: RepoRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(RepositoryUiState())
    val state = _state.asStateFlow()
    private val repositoryRequests = RequestExecutor(viewModelScope)
    private val readmeRequests = RequestExecutor(viewModelScope)

    init {
        refresh()
    }

    fun refresh() {
        refreshRepository()
        refreshReadme()
    }

    fun refreshRepository() {
        val previous = _state.value.repository as? UiState.Ready
        _state.update {
            it.copy(
                repository = previous ?: UiState.Loading,
                refreshingRepository = previous != null,
                repositoryRefreshError = null,
            )
        }
        repositoryRequests.execute(
            block = { repositories.repository(session, repoPath) },
            onResult = { result ->
                val next = result.toUiState()
                _state.update {
                    it.copy(
                        repository = if (next is UiState.Failed && previous != null) previous else next,
                        refreshingRepository = false,
                        repositoryRefreshError = (next as? UiState.Failed)?.error?.takeIf { previous != null },
                    )
                }
            },
        )
    }

    fun refreshReadme() {
        val previous = _state.value.readme as? UiState.Ready
        _state.update {
            it.copy(
                readme = previous ?: UiState.Loading,
                refreshingReadme = previous != null,
                readmeRefreshError = null,
            )
        }
        readmeRequests.execute(
            block = { repositories.readme(session, repoPath) },
            onResult = { result ->
                val next = result.toUiState()
                _state.update {
                    it.copy(
                        readme = if (next is UiState.Failed && previous != null) previous else next,
                        refreshingReadme = false,
                        readmeRefreshError = (next as? UiState.Failed)?.error?.takeIf { previous != null },
                    )
                }
            },
        )
    }
}
