package dev.h1s97x.cnbpocket.ui.activity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.RepoEvent
import dev.h1s97x.cnbpocket.data.repo.ActivityFeed
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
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
    val refreshError: String? = null,
    val scanning: Boolean = false,
    val scanDone: Int = 0,
    val scanTotal: Int = 0,
    val candidateOwnFailed: Boolean = false,
    val candidateStarredFailed: Boolean = false,
    val candidateTruncated: Boolean = false,
    val watchedTruncated: Boolean = false,
) {
    val candidateIncomplete: Boolean
        get() = !watchConfigured && (candidateOwnFailed || candidateStarredFailed || candidateTruncated)
}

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
    private var loadInFlight = false
    private var resumePending = false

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

    /** 离开页面时停掉还在飞的扫描；已完成的仓库窗口仍在仓库缓存里，回来不用重扫。 */
    fun onScreenLeft() {
        if (!loadInFlight) return
        requests.cancel()
        loadInFlight = false
        resumePending = true
        _state.update { it.copy(loadingEarlier = false, scanning = false) }
    }

    /** 上次离开时把扫描取消掉了的话，回到页面要重新发起，补齐未完成的结果。 */
    fun ensureLoaded() {
        if (!loadInFlight && (resumePending || _state.value.entries is UiState.Loading)) {
            resumePending = false
            load(_state.value.hours)
        }
    }

    fun toggleUnreadOnly() {
        _state.update { it.copy(unreadOnly = !it.unreadOnly) }
    }

    fun markRead(event: RepoEvent) {
        activity.markRead(session, username, event.key)
        _state.update { current ->
            current.copy(entries = current.entries.map { entry ->
                if (entry.event.key == event.key) entry.copy(read = true) else entry
            })
        }
    }

    fun markAllRead() {
        val entries = (_state.value.entries as? UiState.Ready)?.value.orEmpty()
        activity.markAllRead(session, username, entries.map { it.event.key }.toSet())
        _state.update { current ->
            current.copy(entries = current.entries.map { entry -> entry.copy(read = true) })
        }
    }

    private fun load(hours: Int) {
        val current = _state.value
        val growing = hours > current.hours
        val sameQuery = hours == current.hours
        // 追加更早的小时或原地刷新时保留已有内容；只有切换筛选范围才回到 Loading。
        val keepContent = current.entries is UiState.Ready && (growing || sameQuery)
        _state.update {
            it.copy(
                hours = hours,
                entries = if (keepContent) it.entries else UiState.Loading,
                loadingEarlier = growing,
                earlierError = null,
                refreshError = null,
                scanning = false,
                scanDone = 0,
                scanTotal = 0,
            )
        }
        loadInFlight = true
        resumePending = false
        requests.execute(
            block = {
                var last: ActivityFeed? = null
                activity.feedProgress(session, username, hours).collect { feed ->
                    last = feed
                    _state.update { state -> state.applyFeed(feed, scanning = true) }
                }
                last ?: error("动态扫描没有返回结果")
            },
            onResult = { result ->
                loadInFlight = false
                _state.update { state ->
                    result.fold(
                        onSuccess = { feed ->
                            state.applyFeed(feed, scanning = false)
                                .copy(loadingEarlier = false, earlierError = null, refreshError = null)
                        },
                        onFailure = { error ->
                            when {
                                growing -> state.copy(
                                    hours = state.hours - HOUR_STEP,
                                    loadingEarlier = false,
                                    scanning = false,
                                    earlierError = message(error),
                                )

                                keepContent && state.entries is UiState.Ready -> state.copy(
                                    scanning = false,
                                    refreshError = message(error),
                                )

                                else -> state.copy(
                                    entries = UiState.Failed(error as? CnbException ?: CnbException.Network(error)),
                                    scanning = false,
                                    refreshError = null,
                                )
                            }
                        },
                    )
                }
            },
        )
    }

    private fun ActivityUiState.applyFeed(feed: ActivityFeed, scanning: Boolean): ActivityUiState =
        copy(
            entries = UiState.Ready(
                feed.events.map { event ->
                    ActivityEntry(event, activity.isRead(session, username, event.key))
                },
            ),
            scannedRepoCount = feed.repoPaths.size,
            candidateCount = feed.candidateCount,
            watchConfigured = feed.watchConfigured,
            failedRepos = feed.failedRepos,
            rangeLabel = "${feed.from.format(RANGE_FORMAT)} ~ ${feed.to.format(RANGE_FORMAT)}",
            updatedAt = feed.updatedAt,
            candidateOwnFailed = feed.candidateOwnFailed,
            candidateStarredFailed = feed.candidateStarredFailed,
            candidateTruncated = feed.candidateTruncated,
            watchedTruncated = feed.watchedTruncated,
            scanning = scanning,
            scanDone = feed.progressDone,
            scanTotal = feed.progressTotal,
        )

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
