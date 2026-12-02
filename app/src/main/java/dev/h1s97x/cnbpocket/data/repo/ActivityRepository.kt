package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.model.RepoEvent
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
    private val settings: SettingsStore,
    private val clients: CnbClientFactory,
) {
    private val api get() = clients.api(settings.host())

    suspend fun feed(): ActivityFeed = coroutineScope {
        val repos = loadRepos()
        val window = LocalDateTime.now(ZoneId.of("Asia/Shanghai"))
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd-H"))
        val results = repos.map { repo ->
            async { runCatching { cnbCall { api.events(repo.path, window) } } }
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

    private suspend fun loadRepos(): List<RepoCard> {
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
        }
        val starredResult = runCatching {
            cnbCall { api.starredRepos(page = 1, pageSize = 30) }
        }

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
