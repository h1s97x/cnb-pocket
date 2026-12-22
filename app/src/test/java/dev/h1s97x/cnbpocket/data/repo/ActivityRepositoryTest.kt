package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbApi
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.ActivityReadStore
import dev.h1s97x.cnbpocket.core.store.ActivityWatchStore
import dev.h1s97x.cnbpocket.data.model.EventActor
import dev.h1s97x.cnbpocket.data.model.EventRepo
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.model.RepoEvent
import java.io.IOException
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyBoolean
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`

class ActivityRepositoryTest {
    private val host = CnbHost.CNB_COOL
    private val otherHost = CnbHost.custom("https://api.private.example/", "https://private.example")
    private val session = CnbSession(host, 1L)
    private val path = "group/shared-repo"
    private val windowFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd-H")
    private val clients = mock(CnbClientFactory::class.java)
    private val reads = mock(ActivityReadStore::class.java)
    private val watch = mock(ActivityWatchStore::class.java)
    private val api = mock(CnbApi::class.java)
    private val repository = ActivityRepository(clients, reads, watch)

    @Test
    fun candidatesReuseCacheForEquivalentSessions() = runBlocking<Unit> {
        val own = listOf(RepoCard("group/own", "own"))
        val starred = listOf(RepoCard("group/starred", "starred"))
        stubCandidates(api, session, own, starred)

        val first = repository.candidates(session)
        val second = repository.candidates(CnbSession(host.copy(), session.generation))

        assertEquals(own, first.own)
        assertEquals(starred, first.starred)
        assertSame(first, second)
        verify(clients, times(1)).api(session)
        verifyCandidatesFetchedOnce(api)
    }

    @Test
    fun configuredWatchScansWatchedReposWithoutLoadingCandidates() = runBlocking<Unit> {
        `when`(clients.api(session)).thenReturn(api)
        `when`(watch.isConfigured(host.id, "alice")).thenReturn(true)
        `when`(watch.watched(host.id, "alice")).thenReturn(setOf(path))
        stubEvents(api, "alice")

        val feed = repository.feed(session, "alice", 1)

        assertTrue(feed.watchConfigured)
        assertEquals(listOf(path), feed.repoPaths)
        assertEquals(1, feed.events.size)
        assertEquals(0, feed.candidateCount)
        assertFalse(feed.candidateOwnFailed)
        assertFalse(feed.candidateStarredFailed)
        assertFalse(feed.candidateTruncated)
        assertFalse(feed.watchedTruncated)
        verify(api, never()).myRepos(anyInt(), anyInt(), any(), anyString(), anyString(), anyBoolean())
        verify(api, never()).starredRepos(anyInt(), anyInt())
    }

    @Test
    fun feedProgressEmitsPartialEventsBeforeSlowRepoFinishes() = runBlocking<Unit> {
        val fast = "group/fast"
        val slow = "group/slow"
        `when`(clients.api(session)).thenReturn(api)
        `when`(watch.isConfigured(host.id, "alice")).thenReturn(true)
        `when`(watch.watched(host.id, "alice")).thenReturn(setOf(fast, slow))
        val slowGate = CompletableDeferred<Unit>()
        `when`(api.events(anyString(), anyString())).thenAnswer { invocation ->
            val repo = invocation.getArgument<String>(0)
            if (repo == slow) runBlocking { slowGate.await() }
            val id = if (repo == fast) 1L else 2L
            listOf(event(id, "alice", invocation.getArgument<String>(1)))
        }

        val partial = CompletableDeferred<ActivityFeed>()
        val feeds = mutableListOf<ActivityFeed>()
        val collector = launch(Dispatchers.Default) {
            repository.feedProgress(session, "alice", 1).collect { feed ->
                feeds += feed
                if (feed.progressDone in 1 until feed.progressTotal && feed.events.isNotEmpty()) {
                    partial.complete(feed)
                    slowGate.complete(Unit)
                }
            }
        }
        val first = partial.await()

        assertEquals(1, first.progressDone)
        assertEquals(2, first.progressTotal)
        assertEquals(1, first.events.size)
        assertEquals(1L, first.events.single().id)
        collector.join()
        val final = feeds.last()
        assertEquals(2, final.progressDone)
        assertEquals(2, final.progressTotal)
        assertEquals(listOf(1L, 2L), final.events.map { it.id }.sorted())
    }

    @Test
    fun feedSurfacesPartialCandidateFailureAndStillLoadsAvailableRepos() = runBlocking<Unit> {
        `when`(clients.api(session)).thenReturn(api)
        `when`(api.myRepos(page = 1, pageSize = 30, role = "Guest"))
            .thenAnswer { throw CnbException.Network(IOException("own failed")) }
        `when`(api.starredRepos(page = 1, pageSize = 30)).thenReturn(listOf(RepoCard(path, "shared-repo")))
        stubEvents(api, "alice")

        val feed = repository.feed(session, "alice", 1)

        assertFalse(feed.watchConfigured)
        assertEquals(listOf(path), feed.repoPaths)
        assertEquals(1, feed.candidateCount)
        assertEquals(1, feed.events.size)
        assertTrue(feed.candidateOwnFailed)
        assertFalse(feed.candidateStarredFailed)
        assertFalse(feed.candidateTruncated)
    }

    @Test
    fun candidatesReportTruncationAfterFiveFullPages() = runBlocking<Unit> {
        `when`(clients.api(session)).thenReturn(api)
        for (page in 1..5) {
            val repos = (1..30).map { index -> RepoCard("group/own-$page-$index", "own-$index") }
            `when`(api.myRepos(page = page, pageSize = 30, role = "Guest")).thenReturn(repos)
        }
        `when`(api.starredRepos(page = 1, pageSize = 30)).thenReturn(emptyList())

        val candidates = repository.candidates(session)

        assertEquals(150, candidates.all.size)
        assertTrue(candidates.truncated)
        assertTrue(candidates.incomplete)
        assertFalse(candidates.ownFailed)
        assertFalse(candidates.starredFailed)
        verify(api, never()).myRepos(page = 6, pageSize = 30, role = "Guest")
    }

    @Test
    fun candidatesDoNotReuseCacheAcrossGenerationsOnSameHost() = runBlocking<Unit> {
        assertCandidatesNotShared(CnbSession(host, session.generation + 1))
    }

    @Test
    fun candidatesDoNotReuseCacheAcrossHostsWithSameGeneration() = runBlocking<Unit> {
        assertCandidatesNotShared(CnbSession(otherHost, session.generation))
    }

    @Test
    fun sameSessionReusesHistoricalWindowsButReloadsCurrentWindow() = runBlocking<Unit> {
        stubCandidates(api, session, listOf(RepoCard(path, "shared-repo")))
        val callsByWindow = mutableMapOf<String, Int>()
        var nextId = 0L
        `when`(api.events(anyString(), anyString())).thenAnswer { invocation ->
            assertEquals(path, invocation.getArgument<String>(0))
            val window = invocation.getArgument<String>(1)
            callsByWindow[window] = (callsByWindow[window] ?: 0) + 1
            listOf(event(++nextId, "alice", window))
        }

        val first = repository.feed(session, "alice", 3)
        val second = repository.feed(session.copy(), "alice", 3)
        assertEquals(3, first.events.size)
        assertEquals(3, second.events.size)
        val firstByWindow = first.events.associateBy { requireNotNull(it.createdAt) }
        val secondByWindow = second.events.associateBy { requireNotNull(it.createdAt) }
        // 从实际请求范围推导窗口，跨整点时也不假设两次的当前小时相同。
        val currentWindow = second.to.minusHours(1).format(windowFormat)
        val reusedWindows = firstByWindow.keys.intersect(secondByWindow.keys) - currentWindow
        assertTrue(reusedWindows.isNotEmpty())
        for (window in reusedWindows) {
            assertEquals(firstByWindow[window], secondByWindow[window])
            assertEquals(1, callsByWindow[window])
            verify(api, times(1)).events(path, window)
        }
        val expectedCurrentCalls = if (currentWindow in firstByWindow) 2 else 1
        assertEquals(expectedCurrentCalls, callsByWindow[currentWindow])
        verify(api, times(expectedCurrentCalls)).events(path, currentWindow)
        assertFalse(firstByWindow[currentWindow] == secondByWindow[currentWindow])
        verifyCandidatesFetchedOnce(api)
    }

    @Test
    fun historicalWindowsDoNotLeakAcrossGenerationsForSameRepositoryPath() = runBlocking<Unit> {
        assertWindowsNotShared(CnbSession(host, session.generation + 1))
    }

    @Test
    fun historicalWindowsDoNotLeakAcrossHostsForSameRepositoryPath() = runBlocking<Unit> {
        assertWindowsNotShared(CnbSession(otherHost, session.generation))
    }

    @Test
    fun readMethodsForwardHostUsernameAndEventKeysWithoutNetworkRequests() {
        val eventKey = "PushEvent:1"
        val eventKeys = setOf(eventKey, "IssueEvent:2")
        val target = CnbSession(otherHost, 7L)
        for (username in listOf<String?>("alice", "bob", null, "", " ")) {
            val expected = username == "alice"
            `when`(reads.isRead(otherHost.id, username, eventKey)).thenReturn(expected)

            assertEquals(expected, repository.isRead(target, username, eventKey))
            repository.markRead(target, username, eventKey)
            repository.markAllRead(target, username, eventKeys)

            verify(reads).isRead(otherHost.id, username, eventKey)
            verify(reads).markRead(otherHost.id, username, eventKey)
            verify(reads).markAllRead(otherHost.id, username, eventKeys)
        }
        verifyNoInteractions(clients, watch)
    }

    private suspend fun assertCandidatesNotShared(nextSession: CnbSession) {
        val nextApi = mock(CnbApi::class.java)
        val firstOwn = listOf(RepoCard("group/alice-own", "alice-own"))
        val firstStarred = listOf(RepoCard("group/alice-starred", "alice-starred"))
        val nextOwn = listOf(RepoCard("group/bob-own", "bob-own"))
        val nextStarred = listOf(RepoCard("group/bob-starred", "bob-starred"))
        stubCandidates(api, session, firstOwn, firstStarred)
        stubCandidates(nextApi, nextSession, nextOwn, nextStarred)

        val first = repository.candidates(session)
        val second = repository.candidates(nextSession)

        assertEquals(ActivityCandidates(firstOwn, firstStarred), first)
        assertEquals(ActivityCandidates(nextOwn, nextStarred), second)
        assertSame(second, repository.candidates(nextSession.copy()))
        verify(clients, times(1)).api(session)
        verify(clients, times(1)).api(nextSession)
        verifyCandidatesFetchedOnce(api)
        verifyCandidatesFetchedOnce(nextApi)
    }

    private suspend fun assertWindowsNotShared(nextSession: CnbSession) {
        val nextApi = mock(CnbApi::class.java)
        val repos = listOf(RepoCard(path, "shared-repo"))
        stubCandidates(api, session, repos)
        stubCandidates(nextApi, nextSession, repos)
        stubEvents(api, "alice")
        stubEvents(nextApi, "bob")

        val first = repository.feed(session, "alice", 3)
        val second = repository.feed(nextSession, "bob", 3)

        assertEquals(listOf(path), first.repoPaths)
        assertEquals(listOf(path), second.repoPaths)
        assertEquals(3, first.events.size)
        assertEquals(3, second.events.size)
        assertTrue(first.events.all { it.actor.username == "alice" })
        assertTrue(second.events.all { it.actor.username == "bob" })
        val firstCurrent = first.to.minusHours(1).format(windowFormat)
        val secondCurrent = second.to.minusHours(1).format(windowFormat)
        val firstWindows = first.events.map { requireNotNull(it.createdAt) }.toSet()
        val secondWindows = second.events.map { requireNotNull(it.createdAt) }.toSet()
        val sharedHistory = firstWindows.intersect(secondWindows) - setOf(firstCurrent, secondCurrent)
        assertTrue(sharedHistory.isNotEmpty())
        for (window in sharedHistory) {
            verify(api, times(1)).events(path, window)
            verify(nextApi, times(1)).events(path, window)
        }
        for (window in secondWindows) {
            verify(nextApi, times(1)).events(path, window)
        }
    }

    private suspend fun stubCandidates(
        targetApi: CnbApi,
        targetSession: CnbSession,
        own: List<RepoCard>,
        starred: List<RepoCard> = emptyList(),
    ) {
        `when`(clients.api(targetSession)).thenReturn(targetApi)
        `when`(targetApi.myRepos(page = 1, pageSize = 30, role = "Guest")).thenReturn(own)
        `when`(targetApi.starredRepos(page = 1, pageSize = 30)).thenReturn(starred)
    }

    private suspend fun verifyCandidatesFetchedOnce(targetApi: CnbApi) {
        verify(targetApi, times(1)).myRepos(page = 1, pageSize = 30, role = "Guest")
        verify(targetApi, times(1)).starredRepos(page = 1, pageSize = 30)
    }

    private suspend fun stubEvents(targetApi: CnbApi, username: String) {
        var nextId = 0L
        `when`(targetApi.events(anyString(), anyString())).thenAnswer { invocation ->
            assertEquals(path, invocation.getArgument<String>(0))
            listOf(event(++nextId, username, invocation.getArgument<String>(1)))
        }
    }

    private fun event(id: Long, username: String, window: String) = RepoEvent(
        id = id,
        type = "PushEvent",
        actor = EventActor(username = username),
        repo = EventRepo(path = path),
        createdAt = window,
    )
}
