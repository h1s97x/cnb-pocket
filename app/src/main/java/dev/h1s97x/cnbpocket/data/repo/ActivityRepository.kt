package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.CnbApi
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.ActivityReadStore
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.model.RepoEvent
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

data class ActivityFeed(
    val events: List<RepoEvent>,
    val scannedRepoCount: Int,
    val failedRepoCount: Int,
    val window: String,
)

class ActivityRepository(
    private val clients: CnbClientFactory,
    private val reads: ActivityReadStore,
) {
    suspend fun feed(session: CnbSession): ActivityFeed = coroutineScope {
        val api = clients.api(session.host, session)
        val repos = loadRepos(api)
        val window = LocalDateTime.now(ZoneId.of("Asia/Shanghai"))
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd-H"))
        val results = repos.map { repo ->
            async {
                try {
                    Result.success(cnbCall { api.events(repo.path, window) })
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    Result.failure(error)
                }
            }
        }.awaitAll()

        val failures = results.mapNotNull { it.exceptionOrNull() }
        if (repos.isNotEmpty() && failures.size == repos.size) throw failures.first()

        ActivityFeed(
            events = results.flatMap { it.getOrNull().orEmpty() }
                .distinctBy { it.key }
                .sortedByDescending { it.createdAt },
            scannedRepoCount = repos.size,
            failedRepoCount = failures.size,
            window = window,
        )
    }

    fun isRead(session: CnbSession, eventKey: String): Boolean = reads.isRead(session.host.id, eventKey)

    fun markRead(session: CnbSession, eventKey: String) = reads.markRead(session.host.id, eventKey)

    fun markAllRead(session: CnbSession, eventKeys: Set<String>) = reads.markAllRead(session.host.id, eventKeys)

    private suspend fun loadRepos(api: CnbApi): List<RepoCard> {
        val ownResult = runCatching {
            cnbCall {
                api.myRepos(
                    page = 1,
                    pageSize = 30,
                    role = "Guest",
                    orderBy = "last_updated_at",
                    desc = true,
                )
            }
        }.onFailure { if (it is CancellationException) throw it }
        val starredResult = runCatching {
            cnbCall { api.starredRepos(page = 1, pageSize = 30) }
        }.onFailure { if (it is CancellationException) throw it }

        if (ownResult.isFailure && starredResult.isFailure) {
            throw ownResult.exceptionOrNull() ?: starredResult.exceptionOrNull()!!
        }

        return (ownResult.getOrNull().orEmpty() + starredResult.getOrNull().orEmpty())
            .distinctBy { it.path }
            .sortedByDescending { repo -> repo.lastUpdatedAt?.time ?: repo.updatedAt.orEmpty() }
            .take(MAX_REPOS)
    }

    private companion object {
        const val MAX_REPOS = 12
    }
}
