package dev.h1s97x.cnbpocket.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.store.ActivityReadStore
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.data.model.RepoEvent
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.ui.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActivityEntry(
    val event: RepoEvent,
    val read: Boolean,
)

data class ActivityUiState(
    val entries: UiState<List<ActivityEntry>> = UiState.Loading,
    val unreadOnly: Boolean = false,
    val scannedRepoCount: Int = 0,
    val failedRepoCount: Int = 0,
    val window: String = "",
)

class ActivityViewModel(
    private val activity: ActivityRepository,
    private val reads: ActivityReadStore,
    private val settings: SettingsStore,
) : ViewModel() {

    private val _state = MutableStateFlow(ActivityUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.update { it.copy(entries = UiState.Loading) }
        viewModelScope.launch {
            val result = runCatching { activity.feed() }
            _state.update { current ->
                result.fold(
                    onSuccess = { feed ->
                        current.copy(
                            entries = UiState.Ready(
                                feed.events.map { event ->
                                    ActivityEntry(
                                        event = event,
                                        read = reads.isRead(settings.host().id, event.key),
                                    )
                                },
                            ),
                            scannedRepoCount = feed.scannedRepoCount,
                            failedRepoCount = feed.failedRepoCount,
                            window = feed.window,
                        )
                    },
                    onFailure = { error ->
                        current.copy(
                            entries = UiState.Failed(
                                error as? CnbException ?: CnbException.Network(error),
                            ),
                        )
                    },
                )
            }
        }
    }

    fun toggleUnreadOnly() {
        _state.update { it.copy(unreadOnly = !it.unreadOnly) }
    }

    fun markRead(event: RepoEvent) {
        reads.markRead(settings.host().id, event.key)
        _state.update { current ->
            current.copy(
                entries = current.entries.map { entry ->
                    if (entry.event.key == event.key) entry.copy(read = true) else entry
                },
            )
        }
    }

    fun markAllRead() {
        val entries = (_state.value.entries as? UiState.Ready)?.value.orEmpty()
        reads.markAllRead(settings.host().id, entries.map { it.event.key }.toSet())
        _state.update { current ->
            current.copy(entries = current.entries.map { entry -> entry.copy(read = true) })
        }
    }
}

private fun UiState<List<ActivityEntry>>.map(
    transform: (ActivityEntry) -> ActivityEntry,
): UiState<List<ActivityEntry>> = when (this) {
    UiState.Loading -> UiState.Loading
    is UiState.Failed -> this
    is UiState.Ready -> UiState.Ready(value.map(transform))
}
