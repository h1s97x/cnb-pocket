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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class MyIssuesViewModelTest {
    private val session = CnbSession(CnbHost.CNB_COOL, 1L)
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
    fun refreshFailurePreservesReadyIssuesAndLoadMoreDeduplicates() = runTest {
        val firstPage = (1..30).map { issue(it.toString()) }
        val secondPage = listOf(issue("30"), issue("31"))
        val error = CnbException.Network(IOException("offline"))
        `when`(
            repositories.myIssues(
                session = session,
                filter = "assigned",
                state = "open",
                page = 1,
                pageSize = 30,
            ),
        ).thenReturn(firstPage).thenAnswer { throw error }
        `when`(
            repositories.myIssues(
                session = session,
                filter = "assigned",
                state = "open",
                page = 2,
                pageSize = 30,
            ),
        ).thenReturn(secondPage)

        val model = MyIssuesViewModel(session, repositories)
        advanceUntilIdle()
        assertTrue(model.state.value.hasMore)

        model.loadMore()
        advanceUntilIdle()
        val entries = (model.state.value.issues as UiState.Ready).value
        assertEquals((1..31).map { it.toString() }, entries.map { it.number })

        model.refresh()
        advanceUntilIdle()
        val retained = (model.state.value.issues as UiState.Ready).value
        assertEquals((1..31).map { it.toString() }, retained.map { it.number })
        assertEquals(error.message, model.state.value.refreshError)
    }
}
