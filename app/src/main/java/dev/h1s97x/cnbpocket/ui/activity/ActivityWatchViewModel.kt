package dev.h1s97x.cnbpocket.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.ActivityWatchStore
import dev.h1s97x.cnbpocket.data.repo.ActivityCandidates
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ActivityWatchUiState(
    val candidates: UiState<ActivityCandidates> = UiState.Loading,
    val selected: Set<String> = emptySet(),
)

class ActivityWatchViewModel(
    private val session: CnbSession,
    private val username: String?,
    private val activity: ActivityRepository,
    private val watch: ActivityWatchStore,
) : ViewModel() {

    private val _state = MutableStateFlow(ActivityWatchUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)

    init {
        if (username != null) {
            _state.update { it.copy(selected = watch.watched(session.host.id, username)) }
        }
        load()
    }

    fun load() {
        _state.update { it.copy(candidates = UiState.Loading) }
        requests.execute(
            block = { activity.candidates(session) },
            onResult = { result ->
                _state.update { current ->
                    val configured = username != null && watch.isConfigured(session.host.id, username)
                    current.copy(
                        candidates = result.toUiState(),
                        selected = if (configured) {
                            current.selected
                        } else {
                            result.getOrNull()?.all?.map { it.path }?.toSet() ?: current.selected
                        },
                    )
                }
            },
        )
    }

    fun toggle(path: String) {
        _state.update {
            it.copy(selected = if (path in it.selected) it.selected - path else it.selected + path)
        }
    }

    fun selectAll() {
        _state.update { it.copy(selected = it.candidates.paths()) }
    }

    fun clearAll() {
        _state.update { it.copy(selected = emptySet()) }
    }

    fun save(onSaved: () -> Unit) {
        val user = username ?: return
        watch.setWatched(session.host.id, user, _state.value.selected)
        onSaved()
    }
}

private fun UiState<ActivityCandidates>.paths(): Set<String> =
    (this as? UiState.Ready)?.value?.all?.map { it.path }?.toSet().orEmpty()
