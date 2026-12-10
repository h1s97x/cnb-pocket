package dev.h1s97x.cnbpocket.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.RepoEvent
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ActivityEntry(
    val event: RepoEvent,
    val read: Boolean,
)

data class ActivityUiState(
    val entries: UiState<List<ActivityEntry>> = UiState.Loading,
    val unreadOnly: Boolean = false,
    val hours: Int = DEFAULT_HOURS,
    val scannedRepoCount: Int = 0,
    val candidateCount: Int = 0,
    val watchConfigured: Boolean = false,
    val failedRepos: List<String> = emptyList(),
    val rangeLabel: String = "",
    val updatedAt: Long = 0L,
    val loadingEarlier: Boolean = false,
    val earlierError: String? = null,
)

const val DEFAULT_HOURS = 6
const val HOUR_STEP = 6
const val MAX_HOURS = 72

class ActivityViewModel(
    private val session: CnbSession,
    private val username: String?,
    private val activity: ActivityRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ActivityUiState())
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)

    init {
        refresh()
    }

    fun refresh() = load(_state.value.hours)

    fun selectHours(hours: Int) {
        if (hours != _state.value.hours) load(hours)
    }

    fun loadEarlier() {
        val next = (_state.value.hours + HOUR_STEP).coerceAtMost(MAX_HOURS)
        if (next != _state.value.hours) load(next)
    }

    fun toggleUnreadOnly() {
        _state.update { it.copy(unreadOnly = !it.unreadOnly) }
    }

    fun markRead(event: RepoEvent) {
        activity.markRead(session, event.key)
        _state.update { current ->
            current.copy(entries = current.entries.map { entry ->
                if (entry.event.key == event.key) entry.copy(read = true) else entry
            })
        }
    }

    fun markAllRead() {
        val entries = (_state.value.entries as? UiState.Ready)?.value.orEmpty()
        activity.markAllRead(session, entries.map { it.event.key }.toSet())
        _state.update { current ->
            current.copy(entries = current.entries.map { entry -> entry.copy(read = true) })
        }
    }

    private fun load(hours: Int) {
        val growing = hours > _state.value.hours
        _state.update {
            it.copy(
                hours = hours,
                entries = if (growing) it.entries else UiState.Loading,
                loadingEarlier = growing,
                earlierError = null,
            )
        }
        requests.execute(
            block = { activity.feed(session, username, hours) },
            onResult = { result ->
                _state.update { current ->
                    result.fold(
                        onSuccess = { feed ->
                            current.copy(
                                entries = UiState.Ready(
                                    feed.events.map { event ->
                                        ActivityEntry(event, activity.isRead(session, event.key))
                                    },
                                ),
                                scannedRepoCount = feed.repoPaths.size,
                                candidateCount = feed.candidateCount,
                                watchConfigured = feed.watchConfigured,
                                failedRepos = feed.failedRepos,
                                rangeLabel = "${feed.from.format(RANGE_FORMAT)} ~ ${feed.to.format(RANGE_FORMAT)}",
                                updatedAt = feed.updatedAt,
                                loadingEarlier = false,
                                earlierError = null,
                            )
                        },
                        onFailure = { error ->
                            current.copy(
                                hours = if (growing) current.hours - HOUR_STEP else current.hours,
                                entries = if (growing) {
                                    current.entries
                                } else {
                                    UiState.Failed(error as? CnbException ?: CnbException.Network(error))
                                },
                                loadingEarlier = false,
                                earlierError = if (growing) message(error) else null,
                            )
                        },
                    )
                }
            },
        )
    }

    private fun message(error: Throwable): String =
        (error as? CnbException)?.message ?: "加载失败，请稍后重试。"

    private companion object {
        val RANGE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:00")
    }
}

private fun UiState<List<ActivityEntry>>.map(
    transform: (ActivityEntry) -> ActivityEntry,
): UiState<List<ActivityEntry>> = when (this) {
    UiState.Loading -> UiState.Loading
    is UiState.Failed -> this
    is UiState.Ready -> UiState.Ready(value.map(transform))
}
