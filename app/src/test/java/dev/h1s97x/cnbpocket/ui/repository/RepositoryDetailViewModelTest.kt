package dev.h1s97x.cnbpocket.ui.repository

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.model.RepoContent
import dev.h1s97x.cnbpocket.data.model.RepoFile
import dev.h1s97x.cnbpocket.data.model.RepoReadme
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoMoreInteractions
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class RepositoryDetailViewModelTest {
    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val repo = "group/pocket"
    private val repositories = mock(RepoRepository::class.java)
    private val card = RepoCard(repo, "pocket", description = "Repository metadata")
    private val readme = RepoReadme(
        RepoContent(type = "tree", sha = "root-sha"),
        RepoFile("README.md", 8, "# Pocket"),
    )

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        `when`(repositories.repository(session, repo)).thenReturn(card)
        `when`(repositories.readme(session, repo)).thenReturn(readme)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialRepositoryFailureDoesNotHideSuccessfulReadme() = runTest {
        val error = CnbException.Forbidden(null, "repo:r", "test-trace")
        `when`(repositories.repository(session, repo)).thenAnswer { throw error }
        val model = RepositoryDetailViewModel(session, repo, repositories)
        assertSame(UiState.Loading, model.state.value.repository)
        assertSame(UiState.Loading, model.state.value.readme)
        advanceUntilIdle()

        assertEquals(UiState.Failed(error), model.state.value.repository)
        assertEquals(UiState.Ready(readme), model.state.value.readme)
        assertFalse(model.state.value.refreshingRepository)
        assertFalse(model.state.value.refreshingReadme)
        assertNull(model.state.value.repositoryRefreshError)
        assertNull(model.state.value.readmeRefreshError)
    }

    @Test
    fun initialReadmeFailureDoesNotHideSuccessfulRepository() = runTest {
        val error = CnbException.NotFound("README.md")
        `when`(repositories.readme(session, repo)).thenAnswer { throw error }
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()

        assertEquals(UiState.Ready(card), model.state.value.repository)
        assertEquals(UiState.Failed(error), model.state.value.readme)
        assertFalse(model.state.value.refreshingRepository)
        assertFalse(model.state.value.refreshingReadme)
        assertNull(model.state.value.repositoryRefreshError)
        assertNull(model.state.value.readmeRefreshError)
    }

    @Test
    fun missingReadmeIsReadyRatherThanFailed() = runTest {
        val empty = readme.copy(file = null)
        `when`(repositories.readme(session, repo)).thenReturn(empty)
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()

        assertEquals(UiState.Ready(empty), model.state.value.readme)
        assertEquals(UiState.Ready(card), model.state.value.repository)
        assertNull(model.state.value.readmeRefreshError)
    }

    @Test
    fun repositoryRetryRequestsOnlyMetadataAndKeepsReadmeVisible() = runTest {
        val error = CnbException.TooManyRequests(60)
        `when`(repositories.repository(session, repo)).thenAnswer { throw error }.thenReturn(card)
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()
        assertEquals(UiState.Failed(error), model.state.value.repository)
        val readyReadme = model.state.value.readme

        model.refreshRepository()
        assertSame(UiState.Loading, model.state.value.repository)
        assertSame(readyReadme, model.state.value.readme)
        assertFalse(model.state.value.refreshingRepository)
        assertFalse(model.state.value.refreshingReadme)
        advanceUntilIdle()

        assertEquals(UiState.Ready(card), model.state.value.repository)
        assertSame(readyReadme, model.state.value.readme)
        verify(repositories, times(2)).repository(session, repo)
        verify(repositories, times(1)).readme(session, repo)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun readmeRetryRequestsOnlyReadmeAndKeepsMetadataVisible() = runTest {
        val error = CnbException.NotFound("README.md")
        `when`(repositories.readme(session, repo)).thenAnswer { throw error }.thenReturn(readme)
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()
        assertEquals(UiState.Failed(error), model.state.value.readme)
        val readyRepository = model.state.value.repository

        model.refreshReadme()
        assertSame(UiState.Loading, model.state.value.readme)
        assertSame(readyRepository, model.state.value.repository)
        assertFalse(model.state.value.refreshingReadme)
        assertFalse(model.state.value.refreshingRepository)
        advanceUntilIdle()

        assertEquals(UiState.Ready(readme), model.state.value.readme)
        assertSame(readyRepository, model.state.value.repository)
        verify(repositories, times(1)).repository(session, repo)
        verify(repositories, times(2)).readme(session, repo)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun failedMetadataRefreshRetainsReadyContentAndOnlySetsMetadataError() = runTest {
        val error = CnbException.TooManyRequests(60)
        `when`(repositories.repository(session, repo)).thenReturn(card).thenAnswer { throw error }
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()
        val before = model.state.value

        model.refreshRepository()
        assertSame(before.repository, model.state.value.repository)
        assertSame(before.readme, model.state.value.readme)
        assertTrue(model.state.value.refreshingRepository)
        assertFalse(model.state.value.refreshingReadme)
        assertNull(model.state.value.repositoryRefreshError)
        advanceUntilIdle()

        assertSame(before.repository, model.state.value.repository)
        assertSame(before.readme, model.state.value.readme)
        assertSame(error, model.state.value.repositoryRefreshError)
        assertNull(model.state.value.readmeRefreshError)
        assertFalse(model.state.value.refreshingRepository)
        verify(repositories, times(2)).repository(session, repo)
        verify(repositories, times(1)).readme(session, repo)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun failedReadmeRefreshRetainsReadyContentAndOnlySetsReadmeError() = runTest {
        val error = CnbException.NotFound("README.md")
        `when`(repositories.readme(session, repo)).thenReturn(readme).thenAnswer { throw error }
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()
        val before = model.state.value

        model.refreshReadme()
        assertSame(before.readme, model.state.value.readme)
        assertSame(before.repository, model.state.value.repository)
        assertTrue(model.state.value.refreshingReadme)
        assertFalse(model.state.value.refreshingRepository)
        assertNull(model.state.value.readmeRefreshError)
        advanceUntilIdle()

        assertSame(before.readme, model.state.value.readme)
        assertSame(before.repository, model.state.value.repository)
        assertSame(error, model.state.value.readmeRefreshError)
        assertNull(model.state.value.repositoryRefreshError)
        assertFalse(model.state.value.refreshingReadme)
        verify(repositories, times(1)).repository(session, repo)
        verify(repositories, times(2)).readme(session, repo)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun fullRefreshFailureRetainsBothValuesAndSuccessfulRetryClearsLocalErrors() = runTest {
        val repositoryError = CnbException.TooManyRequests(60)
        val readmeError = CnbException.NotFound("README.md")
        val freshCard = card.copy(description = "Updated metadata")
        val freshReadme = readme.copy(file = null)
        `when`(repositories.repository(session, repo))
            .thenReturn(card).thenAnswer { throw repositoryError }.thenReturn(freshCard)
        `when`(repositories.readme(session, repo))
            .thenReturn(readme).thenAnswer { throw readmeError }.thenReturn(freshReadme)
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()
        val before = model.state.value

        model.refresh()
        assertTrue(model.state.value.refreshingRepository)
        assertTrue(model.state.value.refreshingReadme)
        advanceUntilIdle()
        assertSame(before.repository, model.state.value.repository)
        assertSame(before.readme, model.state.value.readme)
        assertSame(repositoryError, model.state.value.repositoryRefreshError)
        assertSame(readmeError, model.state.value.readmeRefreshError)
        assertFalse(model.state.value.refreshingRepository)
        assertFalse(model.state.value.refreshingReadme)

        model.refresh()
        assertNull(model.state.value.repositoryRefreshError)
        assertNull(model.state.value.readmeRefreshError)
        assertSame(before.repository, model.state.value.repository)
        assertSame(before.readme, model.state.value.readme)
        assertTrue(model.state.value.refreshingRepository)
        assertTrue(model.state.value.refreshingReadme)
        advanceUntilIdle()

        assertEquals(UiState.Ready(freshCard), model.state.value.repository)
        assertEquals(UiState.Ready(freshReadme), model.state.value.readme)
        assertFalse(model.state.value.refreshingRepository)
        assertFalse(model.state.value.refreshingReadme)
        assertNull(model.state.value.repositoryRefreshError)
        assertNull(model.state.value.readmeRefreshError)
        verify(repositories, times(3)).repository(session, repo)
        verify(repositories, times(3)).readme(session, repo)
        verifyNoMoreInteractions(repositories)
    }

    @Test
    fun pendingMetadataRequestDoesNotBlockReadmeInitialization() = runTest {
        lateinit var pending: Continuation<RepoCard>
        `when`(repositories.repository(session, repo)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<RepoCard>
            pending = continuation
            COROUTINE_SUSPENDED
        }
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()

        assertSame(UiState.Loading, model.state.value.repository)
        assertEquals(UiState.Ready(readme), model.state.value.readme)
        pending.resume(card)
        advanceUntilIdle()
        assertEquals(UiState.Ready(card), model.state.value.repository)
        verify(repositories, times(1)).repository(session, repo)
        verify(repositories, times(1)).readme(session, repo)
    }

    @Test
    fun pendingReadmeRequestDoesNotBlockMetadataInitialization() = runTest {
        lateinit var pending: Continuation<RepoReadme>
        `when`(repositories.readme(session, repo)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<RepoReadme>
            pending = continuation
            COROUTINE_SUSPENDED
        }
        val model = RepositoryDetailViewModel(session, repo, repositories)
        advanceUntilIdle()

        assertEquals(UiState.Ready(card), model.state.value.repository)
        assertSame(UiState.Loading, model.state.value.readme)
        pending.resume(readme)
        advanceUntilIdle()
        assertEquals(UiState.Ready(readme), model.state.value.readme)
        verify(repositories, times(1)).repository(session, repo)
        verify(repositories, times(1)).readme(session, repo)
    }
}
