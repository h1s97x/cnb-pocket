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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class ActivityCandidates(
    val own: List<RepoCard> = emptyList(),
    val starred: List<RepoCard> = emptyList(),
    val ownFailed: Boolean = false,
    val starredFailed: Boolean = false,
    val truncated: Boolean = false,
) {
    val all: List<RepoCard> get() = (own + starred).distinctBy { it.path }

    /** 至少一个候选来源没读全（失败或达到分页上限）。 */
    val incomplete: Boolean get() = ownFailed || starredFailed || truncated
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
    val candidateOwnFailed: Boolean = false,
    val candidateStarredFailed: Boolean = false,
    val candidateTruncated: Boolean = false,
    val watchedTruncated: Boolean = false,
    val progressDone: Int = 0,
    val progressTotal: Int = 0,
)

class ActivityRepository(
    private val clients: CnbClientFactory,
    private val reads: ActivityReadStore,
    private val watch: ActivityWatchStore,
) {
    private class CachedWindow(val events: List<RepoEvent>, val fetchedAt: Long)

    private class CachedCandidates(val candidates: ActivityCandidates, val fetchedAt: Long)

    private data class WindowKey(val session: CnbSession, val path: String, val hour: LocalDateTime)

    private val windows = ConcurrentHashMap<WindowKey, CachedWindow>()
    private val candidateCache = ConcurrentHashMap<CnbSession, CachedCandidates>()

    suspend fun candidates(session: CnbSession): ActivityCandidates {
        val loaded = loadCandidates(session)
        loaded.failure?.let { throw it }
        return loaded.candidates
    }

    private class CandidateLoad(val candidates: ActivityCandidates, val failure: Throwable?)

    private suspend fun loadCandidates(session: CnbSession): CandidateLoad {
        val deadline = System.currentTimeMillis() - CANDIDATE_TTL_MS
        candidateCache.entries.removeAll { it.key != session || it.value.fetchedAt < deadline }
        candidateCache[session]?.let { return CandidateLoad(it.candidates, null) }
        val api = clients.api(session)
        return coroutineScope {
            val ownDeferred = async {
                attempt { paged { api.myRepos(page = it, pageSize = PAGE_SIZE, role = "Guest") } }
            }
            val starredDeferred = async {
                attempt { paged { api.starredRepos(page = it, pageSize = PAGE_SIZE) } }
            }
            val own = ownDeferred.await()
            val starred = starredDeferred.await()
            val bothFailed = own.isFailure && starred.isFailure
            val candidates = ActivityCandidates(
                own = own.getOrNull()?.items.orEmpty(),
                starred = starred.getOrNull()?.items.orEmpty(),
                ownFailed = own.isFailure,
                starredFailed = starred.isFailure,
                truncated = own.getOrNull()?.truncated == true || starred.getOrNull()?.truncated == true,
            )
            // 两个来源都失败时不缓存，让下一次重试能真的重新请求。
            if (!bothFailed) candidateCache[session] = CachedCandidates(candidates, System.currentTimeMillis())
            CandidateLoad(
                candidates = candidates,
                failure = if (bothFailed) own.exceptionOrNull() ?: starred.exceptionOrNull() else null,
            )
        }
    }

    /**
     * 历史小时窗口只拉一次，刷新时只补当前小时和缺口，
     * 所以「加载更早」不会把已经看过的窗口重扫一遍。
     *
     * 配置了关注范围时只扫关注的仓库，不依赖候选列表（候选来源失败也不影响动态）。
     */
    suspend fun feed(session: CnbSession, username: String?, hours: Int): ActivityFeed =
        feedProgress(session, username, hours).last()

    /**
     * 边扫边吐：先完成的任务先产出部分结果，界面不用等全部仓库扫完才有内容。
     */
    fun feedProgress(session: CnbSession, username: String?, hours: Int): Flow<ActivityFeed> = flow {
        val api = clients.api(session)
        val configuredUser = username?.takeIf { watch.isConfigured(session.host.id, it) }
        val configured = configuredUser != null
        val candidateRepos = if (configured) {
            null
        } else {
            val loaded = loadCandidates(session)
            loaded.failure?.let { throw it }
            loaded.candidates
        }
        val watched = if (configuredUser != null) {
            watch.watched(session.host.id, configuredUser).sorted()
        } else {
            emptyList()
        }
        val allCandidatePaths = candidateRepos?.all?.map { it.path }.orEmpty()
        val paths = if (configured) {
            watched.take(MAX_WATCHED_REPOS)
        } else {
            allCandidatePaths.take(MAX_AUTO_REPOS)
        }
        val watchedTruncated = configured && watched.size > paths.size
        val candidatesTruncated = !configured && allCandidatePaths.size > paths.size

        val now = LocalDateTime.now(ZONE).withMinute(0).withSecond(0).withNano(0)
        val range = (0 until hours.coerceIn(1, MAX_HOURS)).map { now.minusHours(it.toLong()) }
        prune(session)

        fun buildFeed(
            events: List<RepoEvent>,
            failures: List<String>,
            done: Int,
            total: Int,
        ) = ActivityFeed(
            events = events,
            repoPaths = paths,
            failedRepos = failures,
            from = range.last(),
            to = range.first().plusHours(1),
            updatedAt = System.currentTimeMillis(),
            watchConfigured = configured,
            candidateCount = if (configured) 0 else paths.size,
            candidateOwnFailed = candidateRepos?.ownFailed == true,
            candidateStarredFailed = candidateRepos?.starredFailed == true,
            candidateTruncated = candidateRepos?.truncated == true || candidatesTruncated,
            watchedTruncated = watchedTruncated,
            progressDone = done,
            progressTotal = total,
        )

        if (paths.isEmpty()) {
            emit(buildFeed(emptyList(), emptyList(), 0, 0))
            return@flow
        }

        val gate = Semaphore(MAX_PARALLEL)
        val tasks = range.flatMap { window -> paths.map { path -> path to window } }
        val results = mutableListOf<Result<List<RepoEvent>>>()
        val failedPaths = mutableListOf<String>()
        var hasEvents = false
        var lastEmitAt = 0L
        coroutineScope {
            val channel = Channel<Pair<String, Result<List<RepoEvent>>>>(Channel.UNLIMITED)
            val jobs = tasks.map { (path, window) ->
                launch {
                    val result = gate.withPermit {
                        windowEvents(api, session, path, window, window == now)
                    }
                    channel.send(path to result)
                }
            }
            launch {
                jobs.forEach { it.join() }
                channel.close()
            }
            for ((path, result) in channel) {
                results += result
                result.exceptionOrNull()?.let { failedPaths += path }
                if (result.getOrNull()?.isNotEmpty() == true) hasEvents = true
                val done = results.size
                if (done == tasks.size) continue
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastEmitAt >= PROGRESS_INTERVAL_MS) {
                    lastEmitAt = nowMs
                    emit(
                        buildFeed(
                            events = if (hasEvents) collectEvents(results) else emptyList(),
                            failures = emptyList(),
                            done = done,
                            total = tasks.size,
                        ),
                    )
                }
            }
        }
        if (failedPaths.size == tasks.size) {
            throw results.first().exceptionOrNull()!!
        }
        emit(buildFeed(collectEvents(results), failedPaths.distinct(), tasks.size, tasks.size))
    }

    private fun collectEvents(results: List<Result<List<RepoEvent>>>): List<RepoEvent> =
        results.flatMap { it.getOrNull().orEmpty() }
            .distinctBy { it.key }
            .sortedByDescending { it.createdAt }

    fun isRead(session: CnbSession, username: String?, eventKey: String): Boolean =
        reads.isRead(session.host.id, username, eventKey)

    fun markRead(session: CnbSession, username: String?, eventKey: String) =
        reads.markRead(session.host.id, username, eventKey)

    fun markAllRead(session: CnbSession, username: String?, eventKeys: Set<String>) =
        reads.markAllRead(session.host.id, username, eventKeys)

    private suspend fun windowEvents(
        api: CnbApi,
        session: CnbSession,
        path: String,
        window: LocalDateTime,
        current: Boolean,
    ): Result<List<RepoEvent>> {
        val key = WindowKey(session, path, window)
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

    private class Paged<T>(val items: List<T>, val truncated: Boolean)

    private suspend fun paged(fetch: suspend (Int) -> List<RepoCard>): Paged<RepoCard> {
        val all = mutableListOf<RepoCard>()
        var page = 1
        var truncated = false
        while (page <= MAX_PAGES) {
            val chunk = fetch(page)
            all += chunk
            if (chunk.size < PAGE_SIZE) break
            if (page == MAX_PAGES) truncated = true
            page++
        }
        return Paged(all, truncated)
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        Result.failure(error)
    }

    private fun prune(session: CnbSession) {
        val deadline = System.currentTimeMillis() - WINDOW_TTL_MS
        windows.entries.removeAll { it.key.session != session || it.value.fetchedAt < deadline }
        if (windows.size > MAX_CACHED_WINDOWS) windows.clear()
    }

    private companion object {
        val ZONE: ZoneId = ZoneId.of("Asia/Shanghai")
        val WINDOW_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-H")
        const val PAGE_SIZE = 30
        const val MAX_PAGES = 5
        const val MAX_HOURS = 72
        const val MAX_PARALLEL = 8
        const val MAX_AUTO_REPOS = 60
        const val MAX_WATCHED_REPOS = 50
        const val MAX_CACHED_WINDOWS = 5000
        const val WINDOW_TTL_MS = 7L * 24 * 60 * 60 * 1000
        const val CANDIDATE_TTL_MS = 10L * 60 * 1000
        const val PROGRESS_INTERVAL_MS = 250L
    }
}
