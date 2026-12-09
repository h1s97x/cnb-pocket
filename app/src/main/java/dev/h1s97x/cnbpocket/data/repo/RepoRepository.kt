package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.BuildLogsResult
import dev.h1s97x.cnbpocket.data.model.BuildStageResult
import dev.h1s97x.cnbpocket.data.model.BuildStatusResult
import dev.h1s97x.cnbpocket.data.model.Issue
import dev.h1s97x.cnbpocket.data.model.IssueComment
import dev.h1s97x.cnbpocket.data.model.PullFile
import dev.h1s97x.cnbpocket.data.model.PullRequest
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.model.Release

class RepoRepository(
    private val clients: CnbClientFactory,
) {
    private fun api(session: CnbSession) = clients.api(session.host, session)

    suspend fun repository(session: CnbSession, repo: String): RepoCard =
        cnbCall { api(session).repository(repo) }

    suspend fun issues(
        session: CnbSession,
        repo: String,
        state: String? = null,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<Issue> = cnbCall {
        api(session).issues(repo = repo, state = state, page = page, pageSize = pageSize)
    }

    suspend fun issue(session: CnbSession, repo: String, number: String): Issue = cnbCall {
        api(session).issue(repo = repo, number = number)
    }

    suspend fun issueComments(
        session: CnbSession,
        repo: String,
        number: String,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<IssueComment> = cnbCall {
        api(session).issueComments(repo = repo, number = number, page = page, pageSize = pageSize)
    }

    suspend fun pulls(
        session: CnbSession,
        repo: String,
        state: String? = null,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<PullRequest> = cnbCall {
        api(session).pulls(repo = repo, state = state, page = page, pageSize = pageSize)
    }

    suspend fun pull(session: CnbSession, repo: String, number: String): PullRequest = cnbCall {
        api(session).pull(repo = repo, number = number)
    }

    suspend fun pullFiles(session: CnbSession, repo: String, number: String): List<PullFile> = cnbCall {
        api(session).pullFiles(repo = repo, number = number)
    }

    suspend fun pullComments(
        session: CnbSession,
        repo: String,
        number: String,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<IssueComment> = cnbCall {
        api(session).pullComments(repo = repo, number = number, page = page, pageSize = pageSize)
    }

    suspend fun releases(session: CnbSession, repo: String, page: Int = 1, pageSize: Int = 30): List<Release> =
        cnbCall { api(session).releases(repo = repo, page = page, pageSize = pageSize) }

    suspend fun release(session: CnbSession, repo: String, releaseId: String): Release =
        cnbCall { api(session).release(repo = repo, releaseId = releaseId) }

    suspend fun buildHistory(session: CnbSession, repo: String, page: Int = 1, pageSize: Int = 30): BuildLogsResult =
        cnbCall { api(session).buildHistory(repo = repo, page = page, pageSize = pageSize) }

    suspend fun buildStatus(session: CnbSession, repo: String, sn: String): BuildStatusResult = cnbCall {
        api(session).buildStatus(repo = repo, sn = sn)
    }

    suspend fun stageLog(
        session: CnbSession,
        repo: String,
        sn: String,
        pipelineId: String,
        stageId: String,
    ): BuildStageResult = cnbCall {
        api(session).stageLog(repo = repo, sn = sn, pipelineId = pipelineId, stageId = stageId)
    }
}
