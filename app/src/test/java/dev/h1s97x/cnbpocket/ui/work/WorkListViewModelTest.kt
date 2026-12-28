package dev.h1s97x.cnbpocket.ui.work

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.Issue
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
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
class WorkListViewModelTest {
    private val session = CnbSession(CnbHost.CNB_COOL, 1L)
    private val repo = "group/repo"
    private val repositories = mock(RepoRepository::class.java)

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun issue(number: String) = Issue(number = number, title = "Issue $number", state = "open")

    @Test
    fun sameFilterRefreshFailurePreservesReadyEntriesAndExposesError() = runTest {
        val initial = listOf(issue("1"), issue("2"))
        val error = CnbException.Network(IOException("offline"))
        `when`(repositories.issues(session = session, repo = repo, state = "open", page = 1, pageSize = 30))
            .thenReturn(initial)
            .thenAnswer { throw error }

        val model = WorkListViewModel(session, repo, WorkType.ISSUE, repositories)
        assertTrue(model.state.value.entries is UiState.Loading)
        advanceUntilIdle()
        assertEquals(listOf("1", "2"), (model.state.value.entries as UiState.Ready).value.map { it.number })
        assertNull(model.state.value.refreshError)

        model.refresh()
        assertTrue(model.state.value.entries is UiState.Ready)
        assertTrue(model.state.value.refreshing)
        advanceUntilIdle()

        val retained = (model.state.value.entries as UiState.Ready).value
        assertEquals(listOf("1", "2"), retained.map { it.number })
        assertEquals(error.message, model.state.value.refreshError)
        assertFalse(model.state.value.refreshing)
    }

    @Test
    fun switchingFilterFailureShowsFailedInsteadOfKeepingPreviousFilterData() = runTest {
        val error = CnbException.Network(IOException("offline"))
        `when`(repositories.issues(session = session, repo = repo, state = "open", page = 1, pageSize = 30))
            .thenReturn(listOf(issue("1")))
        `when`(repositories.issues(session = session, repo = repo, state = "closed", page = 1, pageSize = 30))
            .thenAnswer { throw error }

        val model = WorkListViewModel(session, repo, WorkType.ISSUE, repositories)
        advanceUntilIdle()
        assertTrue(model.state.value.entries is UiState.Ready)

        model.selectFilter(WorkFilter.CLOSED)
        advanceUntilIdle()

        assertEquals(WorkFilter.CLOSED, model.state.value.filter)
        assertTrue(model.state.value.entries is UiState.Failed)
        assertNull(model.state.value.refreshError)
    }

    @Test
    fun loadMoreDeduplicatesOverlappingPagesByNumber() = runTest {
        val firstPage = (1..30).map { issue(it.toString()) }
        val secondPage = (25..54).map { issue(it.toString()) }
        `when`(repositories.issues(session = session, repo = repo, state = "open", page = 1, pageSize = 30))
            .thenReturn(firstPage)
        `when`(repositories.issues(session = session, repo = repo, state = "open", page = 2, pageSize = 30))
            .thenReturn(secondPage)

        val model = WorkListViewModel(session, repo, WorkType.ISSUE, repositories)
        advanceUntilIdle()
        assertTrue(model.state.value.hasMore)

        model.loadMore()
        advanceUntilIdle()

        val entries = (model.state.value.entries as UiState.Ready).value
        assertEquals(54, entries.size)
        assertEquals((1..54).map { it.toString() }, entries.map { it.number })
        assertTrue(model.state.value.hasMore)
    }
}
