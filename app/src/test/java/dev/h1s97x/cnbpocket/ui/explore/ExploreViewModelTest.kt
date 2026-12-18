package dev.h1s97x.cnbpocket.ui.explore

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.RankLanguageList
import dev.h1s97x.cnbpocket.data.model.RankResult
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository.RankPeriod.DAILY
import dev.h1s97x.cnbpocket.data.repo.FeedRepository.RankPeriod.WEEKLY
import dev.h1s97x.cnbpocket.ui.UiState
import java.io.IOException
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class ExploreViewModelTest {
    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val feed = mock(FeedRepository::class.java)
    private val daily = RankResult(listOf(RepoCard("group/daily", "daily")), "2026-01-01")
    private val weekly = RankResult(listOf(RepoCard("group/weekly", "weekly")), "2026-01-02")

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initializationLoadsDailyRank() = runTest {
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        val model = ExploreViewModel(session, feed)

        assertEquals(DAILY, model.state.value.period)
        assertSame(UiState.Loading, model.state.value.ranks)
        advanceUntilIdle()

        assertEquals(UiState.Ready(daily), model.state.value.ranks)
        verify(feed, times(1)).rank(session, DAILY)
        verify(feed, never()).rank(session, WEEKLY)
    }

    @Test
    fun selectingWeeklyLoadsWeeklyRank() = runTest {
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        `when`(feed.rank(session, WEEKLY)).thenReturn(weekly)
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()

        model.selectPeriod(WEEKLY)
        assertEquals(WEEKLY, model.state.value.period)
        assertSame(UiState.Loading, model.state.value.ranks)
        advanceUntilIdle()

        assertEquals(UiState.Ready(weekly), model.state.value.ranks)
        verify(feed, times(1)).rank(session, DAILY)
        verify(feed, times(1)).rank(session, WEEKLY)
    }

    @Test
    fun refreshRetriesFailedRankAndClearsFailure() = runTest {
        val error = CnbException.Network(IOException("test-only-offline"))
        `when`(feed.rank(session, DAILY)).thenAnswer { throw error }.thenReturn(daily)
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()
        assertEquals(UiState.Failed(error), model.state.value.ranks)

        model.refresh()
        assertSame(UiState.Loading, model.state.value.ranks)
        advanceUntilIdle()

        assertEquals(DAILY, model.state.value.period)
        assertEquals(UiState.Ready(daily), model.state.value.ranks)
        verify(feed, times(2)).rank(session, DAILY)
    }

    @Test
    fun selectingSamePeriodDoesNotRepeatPendingOrCompletedRequest() = runTest {
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        `when`(feed.rank(session, WEEKLY)).thenReturn(weekly)
        val model = ExploreViewModel(session, feed)
        model.selectPeriod(DAILY)
        advanceUntilIdle()
        model.selectPeriod(DAILY)
        advanceUntilIdle()
        assertEquals(UiState.Ready(daily), model.state.value.ranks)

        model.selectPeriod(WEEKLY)
        model.selectPeriod(WEEKLY)
        advanceUntilIdle()
        model.selectPeriod(WEEKLY)
        advanceUntilIdle()

        assertEquals(UiState.Ready(weekly), model.state.value.ranks)
        verify(feed, times(1)).rank(session, DAILY)
        verify(feed, times(1)).rank(session, WEEKLY)
    }

    @Test
    fun refreshReloadsSelectedPeriodAndKeepsEmptyRankResult() = runTest {
        val emptyRank = RankResult(updatedAt = "2026-01-03")
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        `when`(feed.rank(session, WEEKLY)).thenReturn(weekly, emptyRank)
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()
        model.selectPeriod(WEEKLY)
        advanceUntilIdle()

        model.refresh()
        assertSame(UiState.Loading, model.state.value.ranks)
        advanceUntilIdle()

        assertEquals(WEEKLY, model.state.value.period)
        assertEquals(UiState.Ready(emptyRank), model.state.value.ranks)
        verify(feed, times(1)).rank(session, DAILY)
        verify(feed, times(2)).rank(session, WEEKLY)
    }

    @Test
    fun rapidSwitchingRejectsLateResultsEvenWhenOldRequestsIgnoreCancellation() = runTest {
        lateinit var oldDaily: Continuation<RankResult>
        lateinit var oldWeekly: Continuation<RankResult>
        val latestDaily = RankResult(listOf(RepoCard("group/latest", "latest")))
        `when`(feed.rank(session, DAILY)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<RankResult>
            oldDaily = continuation
            COROUTINE_SUSPENDED
        }.thenReturn(latestDaily)
        `when`(feed.rank(session, WEEKLY)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<RankResult>
            oldWeekly = continuation
            COROUTINE_SUSPENDED
        }
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()
        assertSame(UiState.Loading, model.state.value.ranks)

        model.selectPeriod(WEEKLY)
        advanceUntilIdle()
        assertSame(UiState.Loading, model.state.value.ranks)
        model.selectPeriod(DAILY)
        advanceUntilIdle()
        assertEquals(UiState.Ready(latestDaily), model.state.value.ranks)

        oldWeekly.resume(weekly)
        advanceUntilIdle()
        assertEquals(UiState.Ready(latestDaily), model.state.value.ranks)
        oldDaily.resume(daily)
        advanceUntilIdle()

        assertEquals(DAILY, model.state.value.period)
        assertEquals(UiState.Ready(latestDaily), model.state.value.ranks)
        assertTrue((model.state.value.ranks as UiState.Ready).value.rankList.isNotEmpty())
        verify(feed, times(2)).rank(session, DAILY)
        verify(feed, times(1)).rank(session, WEEKLY)
    }

    @Test
    fun initializationLoadsTrimmedDistinctLanguageOptions() = runTest {
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        `when`(feed.rankLanguages(session, DAILY)).thenReturn(
            RankLanguageList(languages = listOf(" Kotlin ", "Go", "Kotlin", "", " ")),
        )
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()

        assertEquals(UiState.Ready(listOf("Kotlin", "Go")), model.state.value.languages)
        assertEquals(UiState.Ready(daily), model.state.value.ranks)
    }

    @Test
    fun selectingLanguageReloadsRankWithThatLanguage() = runTest {
        val kotlinRank = RankResult(listOf(RepoCard("group/kotlin", "kotlin")))
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        `when`(feed.rank(session, DAILY, language = "Kotlin")).thenReturn(kotlinRank)
        `when`(feed.rankLanguages(session, DAILY)).thenReturn(
            RankLanguageList(languages = listOf("Kotlin", "Go")),
        )
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()

        model.selectLanguage("Kotlin")
        assertSame(UiState.Loading, model.state.value.ranks)
        assertEquals("Kotlin", model.state.value.language)
        advanceUntilIdle()

        assertEquals(UiState.Ready(kotlinRank), model.state.value.ranks)
        verify(feed, times(1)).rank(session, DAILY, language = "Kotlin")
        verify(feed, times(1)).rank(session, DAILY)
    }

    @Test
    fun languageFailureDoesNotBlockRanksAndCanBeRetried() = runTest {
        val error = CnbException.Network(IOException("test-only-language-offline"))
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        `when`(feed.rankLanguages(session, DAILY)).thenAnswer { throw error }.thenReturn(
            RankLanguageList(languages = listOf("Kotlin")),
        )
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()

        assertEquals(UiState.Ready(daily), model.state.value.ranks)
        assertEquals(UiState.Failed(error), model.state.value.languages)

        model.retryLanguages()
        advanceUntilIdle()

        assertEquals(UiState.Ready(listOf("Kotlin")), model.state.value.languages)
        assertEquals(UiState.Ready(daily), model.state.value.ranks)
        verify(feed, times(1)).rank(session, DAILY)
    }

    @Test
    fun switchingPeriodResetsLanguageAndReloadsLanguagesForThatPeriod() = runTest {
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        `when`(feed.rank(session, DAILY, language = "Kotlin")).thenReturn(
            RankResult(listOf(RepoCard("group/kotlin", "kotlin"))),
        )
        `when`(feed.rank(session, WEEKLY)).thenReturn(weekly)
        `when`(feed.rankLanguages(session, DAILY)).thenReturn(
            RankLanguageList(languages = listOf("Kotlin", "Go")),
        )
        `when`(feed.rankLanguages(session, WEEKLY)).thenReturn(
            RankLanguageList(languages = listOf("Rust")),
        )
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()
        model.selectLanguage("Kotlin")
        advanceUntilIdle()

        model.selectPeriod(WEEKLY)
        assertNull(model.state.value.language)
        advanceUntilIdle()

        assertEquals(WEEKLY, model.state.value.period)
        assertEquals(UiState.Ready(listOf("Rust")), model.state.value.languages)
        assertEquals(UiState.Ready(weekly), model.state.value.ranks)
        verify(feed, times(1)).rankLanguages(session, WEEKLY)
        verify(feed, times(1)).rank(session, WEEKLY)
    }

    @Test
    fun refreshResetsSelectedLanguageWhenNewListNoLongerContainsIt() = runTest {
        `when`(feed.rank(session, DAILY)).thenReturn(daily)
        `when`(feed.rank(session, DAILY, language = "Kotlin")).thenReturn(
            RankResult(listOf(RepoCard("group/kotlin", "kotlin"))),
        )
        `when`(feed.rankLanguages(session, DAILY)).thenReturn(
            RankLanguageList(languages = listOf("Kotlin", "Go")),
            RankLanguageList(languages = listOf("Go")),
        )
        val model = ExploreViewModel(session, feed)
        advanceUntilIdle()
        model.selectLanguage("Kotlin")
        advanceUntilIdle()
        assertEquals("Kotlin", model.state.value.language)

        model.refresh()
        advanceUntilIdle()

        assertNull(model.state.value.language)
        assertEquals(UiState.Ready(listOf("Go")), model.state.value.languages)
        assertEquals(UiState.Ready(daily), model.state.value.ranks)
        verify(feed, times(2)).rankLanguages(session, DAILY)
    }
}
