package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbApi
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.ActivityReadStore
import dev.h1s97x.cnbpocket.core.store.ActivityWatchStore
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.model.RepoEvent
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class ActivityCandidates(
    val own: List<RepoCard> = emptyList(),
    val starred: List<RepoCard> = emptyList(),
) {
    val all: List<RepoCard> get() = (own + starred).distinctBy { it.path }
}

data class ActivityFeed(
    val events: List<RepoEvent>,
    val repoPaths: List<String>,
    val failedRepos: List<String>,
    val from: LocalDateTime,
    val to: LocalDateTime,
    val updatedAt: Long,
    val watchConfigured: Boolean,
    val candidateCount: Int,
)

class ActivityRepository(
    private val clients: CnbClientFactory,
    private val reads: ActivityReadStore,
    private val watch: ActivityWatchStore,
) {
    private class CachedWindow(val events: List<RepoEvent>, val fetchedAt: Long)

    private class CachedCandidates(val candidates: ActivityCandidates, val fetchedAt: Long)

    private val windows = ConcurrentHashMap<String, CachedWindow>()
    private val candidateCache = ConcurrentHashMap<String, CachedCandidates>()

    suspend fun candidates(session: CnbSession): ActivityCandidates {
        candidateCache[session.host.id]?.takeIf { System.currentTimeMillis() - it.fetchedAt < CANDIDATE_TTL_MS }
            ?.let { return it.candidates }
        val api = clients.api(session)
        val own = attempt { paged { api.myRepos(page = it, pageSize = PAGE_SIZE, role = "Guest") } }
        val starred = attempt { paged { api.starredRepos(page = it, pageSize = PAGE_SIZE) } }
        if (own.isFailure && starred.isFailure) {
            throw own.exceptionOrNull() ?: starred.exceptionOrNull()!!
        }
        return ActivityCandidates(own.getOrNull().orEmpty(), starred.getOrNull().orEmpty())
            .also { candidateCache[session.host.id] = CachedCandidates(it, System.currentTimeMillis()) }
    }

    /**
     * 历史小时窗口只拉一次，刷新时只补当前小时和缺口，
     * 所以「加载更早」不会把已经看过的窗口重扫一遍。
     */
    suspend fun feed(session: CnbSession, username: String?, hours: Int): ActivityFeed = coroutineScope {
        val api = clients.api(session)
        val candidateRepos = candidates(session)
        val configured = username != null && watch.isConfigured(session.host.id, username)
        val paths = if (configured) {
            watch.watched(session.host.id, username).sorted()
        } else {
            candidateRepos.all.map { it.path }
        }

        val now = LocalDateTime.now(ZONE).withMinute(0).withSecond(0).withNano(0)
        val range = (0 until hours.coerceIn(1, MAX_HOURS)).map { now.minusHours(it.toLong()) }
        prune()

        val gate = Semaphore(MAX_PARALLEL)
        val tasks = paths.flatMap { path -> range.map { window -> path to window } }
        val results = tasks.map { (path, window) ->
            async { gate.withPermit { windowEvents(api, session, path, window, window == now) } to path }
        }.awaitAll()

        val failures = results.mapNotNull { (result, path) -> result.exceptionOrNull()?.let { path } }
        if (tasks.isNotEmpty() && failures.size == tasks.size) {
            throw results.first().first.exceptionOrNull()!!
        }

        ActivityFeed(
            events = results.flatMap { it.first.getOrNull().orEmpty() }
                .distinctBy { it.key }
                .sortedByDescending { it.createdAt },
            repoPaths = paths,
            failedRepos = failures.distinct(),
            from = range.last(),
            to = range.first().plusHours(1),
            updatedAt = System.currentTimeMillis(),
            watchConfigured = configured,
            candidateCount = candidateRepos.all.size,
        )
    }

    fun isRead(session: CnbSession, eventKey: String): Boolean = reads.isRead(session.host.id, eventKey)

    fun markRead(session: CnbSession, eventKey: String) = reads.markRead(session.host.id, eventKey)

    fun markAllRead(session: CnbSession, eventKeys: Set<String>) = reads.markAllRead(session.host.id, eventKeys)

    private suspend fun windowEvents(
        api: CnbApi,
        session: CnbSession,
        path: String,
        window: LocalDateTime,
        current: Boolean,
    ): Result<List<RepoEvent>> {
        val key = "${session.host.id}:$path:${window.format(WINDOW_FORMAT)}"
        if (!current) windows[key]?.let { return Result.success(it.events) }
        return try {
            val events = cnbCall { api.events(path, window.format(WINDOW_FORMAT)) }
            windows[key] = CachedWindow(events, System.currentTimeMillis())
            Result.success(events)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }

    private suspend fun paged(fetch: suspend (Int) -> List<RepoCard>): List<RepoCard> {
        val all = mutableListOf<RepoCard>()
        var page = 1
        while (page <= MAX_PAGES) {
            val chunk = fetch(page)
            all += chunk
            if (chunk.size < PAGE_SIZE) break
            page++
        }
        return all
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        Result.failure(error)
    }

    private fun prune() {
        val deadline = System.currentTimeMillis() - WINDOW_TTL_MS
        windows.entries.removeAll { it.value.fetchedAt < deadline }
        if (windows.size > MAX_CACHED_WINDOWS) windows.clear()
    }

    private companion object {
        val ZONE: ZoneId = ZoneId.of("Asia/Shanghai")
        val WINDOW_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-H")
        const val PAGE_SIZE = 30
        const val MAX_PAGES = 5
        const val MAX_HOURS = 72
        const val MAX_PARALLEL = 4
        const val MAX_CACHED_WINDOWS = 5000
        const val WINDOW_TTL_MS = 7L * 24 * 60 * 60 * 1000
        const val CANDIDATE_TTL_MS = 10L * 60 * 1000
    }
}
