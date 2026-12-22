package dev.h1s97x.cnbpocket.ui.release

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.Release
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class ReleaseViewModelTest {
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

    private fun release(id: String) = Release(id = id, name = "Release $id", tagName = "v$id")

    @Test
    fun releaseListRefreshFailurePreservesReadyReleasesAndLoadMoreDeduplicates() = runTest {
        val firstPage = (1..30).map { release(it.toString()) }
        val secondPage = (25..54).map { release(it.toString()) }
        val error = CnbException.Network(IOException("offline"))
        `when`(repositories.releases(session = session, repo = repo, page = 1, pageSize = 30))
            .thenReturn(firstPage)
            .thenAnswer { throw error }
        `when`(repositories.releases(session = session, repo = repo, page = 2, pageSize = 30))
            .thenReturn(secondPage)

        val model = ReleaseListViewModel(session, repo, repositories)
        advanceUntilIdle()
        assertTrue(model.state.value.hasMore)

        model.loadMore()
        advanceUntilIdle()
        val loaded = (model.state.value.releases as UiState.Ready).value
        assertEquals((1..54).map { it.toString() }, loaded.map { it.id })

        model.refresh()
        advanceUntilIdle()
        val retained = (model.state.value.releases as UiState.Ready).value
        assertEquals((1..54).map { it.toString() }, retained.map { it.id })
        assertEquals(error.message, model.state.value.refreshError)
    }

    @Test
    fun releaseDetailRefreshFailurePreservesReadyReleaseAndExposesError() = runTest {
        val release = release("1")
        val error = CnbException.Network(IOException("offline"))
        `when`(repositories.release(session = session, repo = repo, releaseId = "1"))
            .thenReturn(release)
            .thenAnswer { throw error }

        val model = ReleaseDetailViewModel(session, repo, "1", repositories)
        advanceUntilIdle()
        assertEquals(release, (model.state.value.release as UiState.Ready).value)
        assertNull(model.state.value.refreshError)

        model.refresh()
        advanceUntilIdle()

        assertEquals(release, (model.state.value.release as UiState.Ready).value)
        assertEquals(error.message, model.state.value.refreshError)
    }
}
