package dev.h1s97x.cnbpocket.ui.home

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.core.model.RepoCard
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.UiState
import java.io.IOException
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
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
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val session = CnbSession(CnbHost.CNB_COOL, 1)
    private val auth = mock(AuthRepository::class.java)
    private val feed = mock(FeedRepository::class.java)

    @Before
    fun setUp() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        `when`(auth.currentUser()).thenReturn(Result.success(CnbUser("alice")))
        `when`(feed.myRepos(session)).thenReturn(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialAccountFailureIsVisibleWithoutHidingRepositoryContent() = runTest {
        val error = CnbException.Forbidden(null, "account-profile:r", "test-trace")
        `when`(auth.currentUser()).thenReturn(Result.failure(error))
        val model = HomeViewModel(session, auth, feed)
        assertTrue(model.state.value.accountLoading)
        advanceUntilIdle()

        assertSame(error, model.state.value.accountError)
        assertFalse(model.state.value.accountLoading)
        assertNull(model.state.value.account)
        assertTrue(model.state.value.repos is UiState.Ready)
    }

    @Test
    fun retryClearsErrorThenLoadsAccountWithoutReloadingRepositories() = runTest {
        val user = CnbUser("alice", nickname = "Alice")
        `when`(auth.currentUser()).thenReturn(
            Result.failure(CnbException.Network(IOException("test-only-offline"))),
            Result.success(user),
        )
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        assertTrue(model.state.value.accountError is CnbException.Network)

        model.loadAccount()
        assertNull(model.state.value.accountError)
        assertTrue(model.state.value.accountLoading)
        advanceUntilIdle()

        assertEquals(user, model.state.value.account)
        assertNull(model.state.value.accountError)
        assertFalse(model.state.value.accountLoading)
        verify(auth, times(2)).currentUser()
        verify(feed, times(1)).myRepos(session)
    }

    @Test
    fun failedRefreshRetainsLastSuccessfulAccountAndReportsFailure() = runTest {
        val user = CnbUser("alice")
        val error = CnbException.TooManyRequests(120)
        `when`(auth.currentUser()).thenReturn(Result.success(user), Result.failure(error))
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        assertEquals(user, model.state.value.account)

        model.refresh()
        assertEquals(user, model.state.value.account)
        advanceUntilIdle()

        assertEquals(user, model.state.value.account)
        assertSame(error, model.state.value.accountError)
        assertFalse(model.state.value.accountLoading)
    }

    @Test
    fun unexpectedAccountErrorUsesExistingErrorModel() = runTest {
        `when`(auth.currentUser()).thenReturn(Result.failure(IOException("test-only-offline")))
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()

        assertTrue(model.state.value.accountError is CnbException.Network)
        assertEquals("网络不可用或连接失败，请检查网络后重试。", model.state.value.accountError?.message)
        assertFalse(model.state.value.accountLoading)
    }

    @Test
    fun cancellationIsNotPresentedAsAnAccountError() = runTest {
        `when`(auth.currentUser()).thenThrow(CancellationException("test-only-cancelled"))
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()

        assertNull(model.state.value.accountError)
        assertNull(model.state.value.account)
    }

    @Test
    fun newSearchImmediatelyHidesOldResultsAndResetsPagination() = runTest {
        val old = repos("old")
        val match = listOf(RepoCard("alice/match", "match"))
        `when`(feed.myRepos(session)).thenReturn(old)
        `when`(feed.myRepos(session, search = "match")).thenReturn(match)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        assertEquals(UiState.Ready(old), model.state.value.repos)
        assertTrue(model.state.value.hasMore)

        model.onQueryChange(" match ")
        assertEquals(" match ", model.state.value.query)
        assertSame(UiState.Loading, model.state.value.repos)
        assertFalse(model.state.value.hasMore)
        assertFalse(model.state.value.refreshing)
        assertFalse(model.state.value.loadingMore)
        assertNull(model.state.value.refreshError)
        model.loadMore()
        advanceUntilIdle()

        assertEquals(UiState.Ready(match), model.state.value.repos)
        assertFalse(model.state.value.hasMore)
        verify(feed, never()).myRepos(session, page = 2, search = "match")
    }

    @Test
    fun scopeChangeClearsRefreshFailureAndLoadsOnlyNewScope() = runTest {
        val old = repos("owner")
        val guest = listOf(RepoCard("team/guest", "guest"))
        val error = CnbException.Network(IOException("test-only-offline"))
        `when`(feed.myRepos(session)).thenReturn(old).thenAnswer { throw error }
        `when`(feed.myRepos(session, role = "Guest")).thenReturn(guest)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.refresh()
        advanceUntilIdle()
        assertSame(error, model.state.value.refreshError)

        model.selectScope(RepoScope.GUEST)
        assertSame(UiState.Loading, model.state.value.repos)
        assertFalse(model.state.value.hasMore)
        assertFalse(model.state.value.refreshing)
        assertNull(model.state.value.refreshError)
        advanceUntilIdle()

        assertEquals(RepoScope.GUEST, model.state.value.scope)
        assertEquals(UiState.Ready(guest), model.state.value.repos)
        assertEquals("alice", model.state.value.account?.username)
    }

    @Test
    fun lateSearchSuccessAndFailureCannotOverwriteLatestRefresh() = runTest {
        lateinit var first: Continuation<List<RepoCard>>
        lateinit var second: Continuation<List<RepoCard>>
        val latest = listOf(RepoCard("alice/latest", "latest"))
        `when`(feed.myRepos(session, search = "first")).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<List<RepoCard>>
            first = continuation
            COROUTINE_SUSPENDED
        }
        `when`(feed.myRepos(session, search = "second")).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<List<RepoCard>>
            second = continuation
            COROUTINE_SUSPENDED
        }.thenReturn(latest)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.onQueryChange("first")
        advanceUntilIdle()
        model.onQueryChange("second")
        assertSame(UiState.Loading, model.state.value.repos)
        advanceUntilIdle()
        model.refresh()
        advanceUntilIdle()
        assertEquals(UiState.Ready(latest), model.state.value.repos)

        first.resume(repos("stale"))
        second.resumeWithException(CnbException.Network(IOException("test-only-stale")))
        advanceUntilIdle()

        assertEquals("second", model.state.value.query)
        assertEquals(UiState.Ready(latest), model.state.value.repos)
        assertFalse(model.state.value.hasMore)
        assertFalse(model.state.value.refreshing)
        assertNull(model.state.value.refreshError)
        assertNull(model.state.value.loadMoreError)
    }

    @Test
    fun sameScopeRefreshFailurePreservesListHasMoreAndNextPage() = runTest {
        val first = repos("first")
        val second = repos("second")
        val third = listOf(RepoCard("alice/third", "third"))
        val error = CnbException.TooManyRequests(120)
        `when`(feed.myRepos(session)).thenReturn(first).thenAnswer { throw error }
        `when`(feed.myRepos(session, page = 2)).thenReturn(second)
        `when`(feed.myRepos(session, page = 3)).thenReturn(third)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.loadMore()
        advanceUntilIdle()

        model.refresh()
        assertTrue(model.state.value.refreshing)
        assertEquals(UiState.Ready(first + second), model.state.value.repos)
        assertTrue(model.state.value.hasMore)
        model.loadMore()
        advanceUntilIdle()

        assertFalse(model.state.value.refreshing)
        assertSame(error, model.state.value.refreshError)
        assertEquals(UiState.Ready(first + second), model.state.value.repos)
        assertTrue(model.state.value.hasMore)
        assertNull(model.state.value.accountError)
        verify(feed, never()).myRepos(session, page = 3)
        model.loadMore()
        advanceUntilIdle()
        assertEquals(UiState.Ready(first + second + third), model.state.value.repos)
        verify(feed).myRepos(session, page = 3)
    }

    @Test
    fun retryRefreshSuccessReplacesFirstPageAndRestartsPagination() = runTest {
        val first = repos("old-first")
        val second = repos("old-second")
        val fresh = repos("fresh")
        val freshSecond = listOf(RepoCard("alice/fresh-second", "fresh-second"))
        val error = CnbException.Network(IOException("test-only-offline"))
        `when`(feed.myRepos(session)).thenReturn(first).thenAnswer { throw error }.thenReturn(fresh)
        `when`(feed.myRepos(session, page = 2)).thenReturn(second, freshSecond)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.loadMore()
        advanceUntilIdle()
        model.refresh()
        advanceUntilIdle()
        assertSame(error, model.state.value.refreshError)

        model.refresh()
        assertTrue(model.state.value.refreshing)
        assertNull(model.state.value.refreshError)
        assertEquals(UiState.Ready(first + second), model.state.value.repos)
        advanceUntilIdle()

        assertEquals(UiState.Ready(fresh), model.state.value.repos)
        assertFalse(model.state.value.refreshing)
        assertNull(model.state.value.refreshError)
        assertTrue(model.state.value.hasMore)
        model.loadMore()
        advanceUntilIdle()
        assertEquals(UiState.Ready(fresh + freshSecond), model.state.value.repos)
        verify(feed, times(2)).myRepos(session, page = 2)
        verify(feed, never()).myRepos(session, page = 3)
    }

    @Test
    fun sameQueryRefreshFailureKeepsMatchesAndRetryCanReturnEmpty() = runTest {
        val matches = repos("match")
        val error = CnbException.Forbidden(null, "repo:r", "test-trace")
        `when`(feed.myRepos(session, search = "match"))
            .thenReturn(matches).thenAnswer { throw error }.thenReturn(emptyList())
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.onQueryChange("match")
        advanceUntilIdle()

        model.refresh()
        advanceUntilIdle()
        assertEquals("match", model.state.value.query)
        assertEquals(UiState.Ready(matches), model.state.value.repos)
        assertSame(error, model.state.value.refreshError)
        assertTrue(model.state.value.hasMore)

        model.refresh()
        advanceUntilIdle()
        assertEquals("match", model.state.value.query)
        assertEquals(UiState.Ready(emptyList<RepoCard>()), model.state.value.repos)
        assertFalse(model.state.value.hasMore)
        assertNull(model.state.value.refreshError)
    }

    @Test
    fun paginationDeduplicatesPathsButHasMoreUsesRawPageSize() = runTest {
        val first = repos("first")
        val newRepo = RepoCard("alice/new", "new")
        val second = List(29) { first[it].copy(description = "duplicate") } + newRepo
        val third = listOf(newRepo, newRepo, RepoCard("alice/last", "last"))
        `when`(feed.myRepos(session)).thenReturn(first)
        `when`(feed.myRepos(session, page = 2)).thenReturn(second)
        `when`(feed.myRepos(session, page = 3)).thenReturn(third)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()

        model.loadMore()
        model.loadMore()
        advanceUntilIdle()
        assertEquals(UiState.Ready(first + newRepo), model.state.value.repos)
        assertTrue(model.state.value.hasMore)
        verify(feed, times(1)).myRepos(session, page = 2)
        model.loadMore()
        advanceUntilIdle()
        assertEquals(UiState.Ready(first + newRepo + third.last()), model.state.value.repos)
        assertFalse(model.state.value.hasMore)
    }

    @Test
    fun paginationFailureKeepsReadyAndRetriesSamePage() = runTest {
        val first = repos("first")
        val second = listOf(RepoCard("alice/second", "second"))
        val error = CnbException.Network(IOException("test-only-offline"))
        `when`(feed.myRepos(session)).thenReturn(first)
        `when`(feed.myRepos(session, page = 2)).thenAnswer { throw error }.thenReturn(second)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        val ready = model.state.value.repos

        model.loadMore()
        assertTrue(model.state.value.loadingMore)
        advanceUntilIdle()
        assertSame(ready, model.state.value.repos)
        assertTrue(model.state.value.hasMore)
        assertFalse(model.state.value.loadingMore)
        assertEquals(error.message, model.state.value.loadMoreError)
        assertNull(model.state.value.refreshError)

        model.loadMore()
        assertNull(model.state.value.loadMoreError)
        advanceUntilIdle()
        assertEquals(UiState.Ready(first + second), model.state.value.repos)
        assertFalse(model.state.value.hasMore)
        verify(feed, times(2)).myRepos(session, page = 2)
        verify(feed, never()).myRepos(session, page = 3)
    }

    @Test
    fun cancelledPaginationFailureCannotContaminateNewQueryOrItsPage() = runTest {
        lateinit var oldPage: Continuation<List<RepoCard>>
        val matches = repos("match")
        val next = listOf(RepoCard("alice/next-match", "next-match"))
        `when`(feed.myRepos(session)).thenReturn(repos("old"))
        `when`(feed.myRepos(session, page = 2)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<List<RepoCard>>
            oldPage = continuation
            COROUTINE_SUSPENDED
        }
        `when`(feed.myRepos(session, search = "match")).thenReturn(matches)
        `when`(feed.myRepos(session, page = 2, search = "match")).thenReturn(next)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.loadMore()
        advanceUntilIdle()
        assertTrue(model.state.value.loadingMore)

        model.onQueryChange("match")
        assertSame(UiState.Loading, model.state.value.repos)
        assertFalse(model.state.value.loadingMore)
        oldPage.resumeWithException(CnbException.Network(IOException("test-only-stale")))
        advanceUntilIdle()
        assertEquals(UiState.Ready(matches), model.state.value.repos)
        assertNull(model.state.value.loadMoreError)
        assertNull(model.state.value.refreshError)
        model.loadMore()
        advanceUntilIdle()
        assertEquals(UiState.Ready(matches + next), model.state.value.repos)
        verify(feed).myRepos(session, page = 2, search = "match")
    }

    @Test
    fun newerRefreshRejectsLateRefreshFailureAndCancelledPageSuccess() = runTest {
        lateinit var oldPage: Continuation<List<RepoCard>>
        lateinit var oldRefresh: Continuation<List<RepoCard>>
        val initial = repos("initial")
        val fresh = repos("fresh")
        val next = listOf(RepoCard("alice/next", "next"))
        `when`(feed.myRepos(session)).thenReturn(initial).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<List<RepoCard>>
            oldRefresh = continuation
            COROUTINE_SUSPENDED
        }.thenReturn(fresh)
        `when`(feed.myRepos(session, page = 2)).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<List<RepoCard>>
            oldPage = continuation
            COROUTINE_SUSPENDED
        }.thenReturn(next)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.loadMore()
        advanceUntilIdle()
        model.refresh()
        advanceUntilIdle()
        assertTrue(model.state.value.refreshing)
        assertFalse(model.state.value.loadingMore)
        model.refresh()
        advanceUntilIdle()
        assertEquals(UiState.Ready(fresh), model.state.value.repos)

        oldPage.resume(repos("stale-page"))
        oldRefresh.resumeWithException(CnbException.Network(IOException("test-only-stale")))
        advanceUntilIdle()
        assertEquals(UiState.Ready(fresh), model.state.value.repos)
        assertNull(model.state.value.refreshError)
        assertNull(model.state.value.loadMoreError)
        assertFalse(model.state.value.refreshing)
        model.loadMore()
        advanceUntilIdle()
        assertEquals(UiState.Ready(fresh + next), model.state.value.repos)
        verify(feed, times(2)).myRepos(session, page = 2)
    }

    @Test
    fun starScopeClearsSearchAndNeverUsesFakeSearch() = runTest {
        val starred = listOf(RepoCard("team/starred", "starred"))
        `when`(feed.myRepos(session, search = "match")).thenReturn(repos("match"))
        `when`(feed.starredRepos(session)).thenReturn(starred)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.onQueryChange("match")
        advanceUntilIdle()

        model.selectScope(RepoScope.STAR)
        assertEquals("", model.state.value.query)
        assertSame(UiState.Loading, model.state.value.repos)
        model.onQueryChange("ignored")
        advanceUntilIdle()
        assertEquals("", model.state.value.query)
        assertEquals(UiState.Ready(starred), model.state.value.repos)
        verify(feed, times(1)).starredRepos(session)
        verify(feed, never()).myRepos(session, search = "ignored")
    }

    @Test
    fun queryChangeCancelsRefreshAndClearsLocalStatusImmediately() = runTest {
        lateinit var oldRefresh: Continuation<List<RepoCard>>
        val freshQuery = listOf(RepoCard("alice/new-query", "new-query"))
        `when`(feed.myRepos(session)).thenReturn(repos("old")).thenAnswer { invocation ->
            @Suppress("UNCHECKED_CAST")
            val continuation = invocation.rawArguments.last() as Continuation<List<RepoCard>>
            oldRefresh = continuation
            COROUTINE_SUSPENDED
        }
        `when`(feed.myRepos(session, search = "new")).thenReturn(freshQuery)
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.refresh()
        advanceUntilIdle()
        assertTrue(model.state.value.refreshing)

        model.onQueryChange("new")
        assertSame(UiState.Loading, model.state.value.repos)
        assertFalse(model.state.value.refreshing)
        assertFalse(model.state.value.hasMore)
        assertNull(model.state.value.refreshError)
        advanceUntilIdle()
        oldRefresh.resume(repos("stale-refresh"))
        advanceUntilIdle()
        assertEquals("new", model.state.value.query)
        assertEquals(UiState.Ready(freshQuery), model.state.value.repos)
        assertFalse(model.state.value.hasMore)
    }

    @Test
    fun failedNewSearchDoesNotRestoreOldResults() = runTest {
        val error = CnbException.Network(IOException("test-only-offline"))
        `when`(feed.myRepos(session)).thenReturn(repos("old"))
        `when`(feed.myRepos(session, search = "new")).thenAnswer { throw error }
        val model = HomeViewModel(session, auth, feed)
        advanceUntilIdle()
        model.onQueryChange("new")
        advanceUntilIdle()

        assertEquals("new", model.state.value.query)
        assertEquals(UiState.Failed(error), model.state.value.repos)
        assertFalse(model.state.value.hasMore)
        assertNull(model.state.value.refreshError)
        assertEquals("alice", model.state.value.account?.username)
    }

    private fun repos(prefix: String): List<RepoCard> =
        List(30) { RepoCard("alice/$prefix-$it", "$prefix-$it") }
}
