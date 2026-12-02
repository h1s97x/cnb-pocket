package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.store.SettingsStore
import dev.h1s97x.cnbpocket.data.model.BuildLogsResult
import dev.h1s97x.cnbpocket.data.model.BuildStageResult
import dev.h1s97x.cnbpocket.data.model.BuildStatusResult
import dev.h1s97x.cnbpocket.data.model.Issue
import dev.h1s97x.cnbpocket.data.model.IssueComment
import dev.h1s97x.cnbpocket.data.model.PullFile
import dev.h1s97x.cnbpocket.data.model.PullRequest
import dev.h1s97x.cnbpocket.data.model.RepoCard

class RepoRepository(
    private val settings: SettingsStore,
    private val clients: CnbClientFactory,
) {
    private val api get() = clients.api(settings.host())

    suspend fun repository(repo: String): RepoCard = cnbCall { api.repository(repo) }

    suspend fun issues(
        repo: String,
        state: String? = null,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<Issue> = cnbCall {
        api.issues(repo = repo, state = state, page = page, pageSize = pageSize)
    }

    suspend fun issue(repo: String, number: String): Issue = cnbCall {
        api.issue(repo = repo, number = number)
    }

    suspend fun issueComments(
        repo: String,
        number: String,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<IssueComment> = cnbCall {
        api.issueComments(repo = repo, number = number, page = page, pageSize = pageSize)
    }

    suspend fun pulls(
        repo: String,
        state: String? = null,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<PullRequest> = cnbCall {
        api.pulls(repo = repo, state = state, page = page, pageSize = pageSize)
    }

    suspend fun pull(repo: String, number: String): PullRequest = cnbCall {
        api.pull(repo = repo, number = number)
    }

    suspend fun pullFiles(repo: String, number: String): List<PullFile> = cnbCall {
        api.pullFiles(repo = repo, number = number)
    }

    suspend fun pullComments(
        repo: String,
        number: String,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<IssueComment> = cnbCall {
        api.pullComments(repo = repo, number = number, page = page, pageSize = pageSize)
    }

    suspend fun buildHistory(repo: String, page: Int = 1, pageSize: Int = 30): BuildLogsResult =
        cnbCall { api.buildHistory(repo = repo, page = page, pageSize = pageSize) }

    suspend fun buildStatus(repo: String, sn: String): BuildStatusResult = cnbCall {
        api.buildStatus(repo = repo, sn = sn)
    }

    suspend fun stageLog(repo: String, sn: String, pipelineId: String, stageId: String): BuildStageResult =
        cnbCall { api.stageLog(repo = repo, sn = sn, pipelineId = pipelineId, stageId = stageId) }
}
