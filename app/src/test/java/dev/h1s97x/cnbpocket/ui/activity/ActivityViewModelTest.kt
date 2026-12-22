package dev.h1s97x.cnbpocket.ui.activity

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.repo.ActivityFeed
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.ui.UiState
import java.io.IOException
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class ActivityViewModelTest {
    private val session = CnbSession(CnbHost.CNB_COOL, 1L)
    private val activity = mock(ActivityRepository::class.java)

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun feed(
        ownFailed: Boolean = false,
        starredFailed: Boolean = false,
        truncated: Boolean = false,
        watchConfigured: Boolean = false,
    ): ActivityFeed {
        val now = LocalDateTime.now()
        return ActivityFeed(
            events = emptyList(),
            repoPaths = if (watchConfigured) listOf("group/watched") else listOf("group/repo"),
            failedRepos = emptyList(),
            from = now.minusHours(6),
            to = now,
            updatedAt = 1L,
            watchConfigured = watchConfigured,
            candidateCount = if (watchConfigured) 0 else 1,
            candidateOwnFailed = ownFailed,
            candidateStarredFailed = starredFailed,
            candidateTruncated = truncated,
        )
    }

    @Test
    fun refreshFailurePreservesReadyEntriesAndExposesRefreshError() = runTest {
        val error = CnbException.Network(IOException("offline"))
        `when`(activity.feedProgress(session, "alice", 6))
            .thenReturn(flowOf(feed()))
            .thenAnswer { throw error }

        val model = ActivityViewModel(session, "alice", activity)
        advanceUntilIdle()
        assertTrue(model.state.value.entries is UiState.Ready)
        assertNull(model.state.value.refreshError)

        model.refresh()
        advanceUntilIdle()

        assertTrue(model.state.value.entries is UiState.Ready)
        assertEquals(error.message, model.state.value.refreshError)
        assertFalse(model.state.value.loadingEarlier)
    }

    @Test
    fun candidateFailuresAreExposedSeparatelyFromFeed() = runTest {
        `when`(activity.feedProgress(session, "alice", 6))
            .thenReturn(flowOf(feed(ownFailed = true, truncated = true)))

        val model = ActivityViewModel(session, "alice", activity)
        advanceUntilIdle()

        assertTrue(model.state.value.entries is UiState.Ready)
        assertTrue(model.state.value.candidateOwnFailed)
        assertFalse(model.state.value.candidateStarredFailed)
        assertTrue(model.state.value.candidateTruncated)
        assertTrue(model.state.value.candidateIncomplete)
        assertNull(model.state.value.refreshError)
    }

    @Test
    fun partialFeedIsVisibleWhileScanningAndClearsWhenFinished() = runTest {
        val gate = CompletableDeferred<Unit>()
        `when`(activity.feedProgress(session, "alice", 6)).thenReturn(
            flow {
                emit(feed().copy(progressDone = 1, progressTotal = 2))
                gate.await()
                emit(feed().copy(progressDone = 2, progressTotal = 2))
            },
        )

        val model = ActivityViewModel(session, "alice", activity)
        // 初始帧仍是 Loading，流吐出第一个部分结果后即可看到内容。
        assertTrue(model.state.value.entries is UiState.Loading)
        advanceUntilIdle()

        assertTrue(model.state.value.entries is UiState.Ready)
        assertTrue(model.state.value.scanning)
        assertEquals(1, model.state.value.scanDone)
        assertEquals(2, model.state.value.scanTotal)

        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(model.state.value.entries is UiState.Ready)
        assertFalse(model.state.value.scanning)
        assertEquals(2, model.state.value.scanDone)
        assertEquals(2, model.state.value.scanTotal)
    }

    @Test
    fun configuredWatchIsNotReportedAsIncompleteCandidates() = runTest {
        `when`(activity.feedProgress(session, "alice", 6))
            .thenReturn(flowOf(feed(watchConfigured = true)))

        val model = ActivityViewModel(session, "alice", activity)
        advanceUntilIdle()

        assertTrue(model.state.value.entries is UiState.Ready)
        assertTrue(model.state.value.watchConfigured)
        assertFalse(model.state.value.candidateIncomplete)
    }
}
