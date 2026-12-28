package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.api.generated.apis.IssuesApi
import dev.h1s97x.cnbpocket.api.generated.apis.PullsApi
import dev.h1s97x.cnbpocket.api.generated.apis.RepoLabelsApi
import dev.h1s97x.cnbpocket.api.generated.models.ApiLabel
import dev.h1s97x.cnbpocket.api.generated.models.ApiPull
import dev.h1s97x.cnbpocket.api.generated.models.ApiPullCreationForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostIssueAssigneesForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostIssueLabelsForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostPullAssigneesForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostPullLabelsForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiPostPullReviewersForm
import dev.h1s97x.cnbpocket.api.generated.models.ApiUserInfo
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession

class IssueCollabRepository(private val clients: CnbClientFactory) {
    suspend fun repoLabels(session: CnbSession, repo: String): List<ApiLabel> = cnbCall {
        clients.generatedApi(session, RepoLabelsApi::class.java).listLabels(repo, pageSize = 100)
    }

    suspend fun issueLabels(session: CnbSession, repo: String, number: Int): List<ApiLabel> = cnbCall {
        clients.generatedApi(session, IssuesApi::class.java).listIssueLabels(repo, number, pageSize = 100)
    }

    suspend fun addIssueLabel(session: CnbSession, repo: String, number: Int, name: String): ApiLabel = cnbCall {
        clients.generatedApi(session, IssuesApi::class.java)
            .postIssueLabels(repo, number, ApiPostIssueLabelsForm(labels = listOf(name)))
    }

    suspend fun removeIssueLabel(session: CnbSession, repo: String, number: Int, name: String) = cnbCall {
        clients.generatedApi(session, IssuesApi::class.java).deleteIssueLabel(repo, number, name)
    }

    suspend fun issueAssignees(session: CnbSession, repo: String, number: String): List<ApiUserInfo> = cnbCall {
        clients.generatedApi(session, IssuesApi::class.java).listIssueAssignees(repo, number)
    }

    suspend fun addIssueAssignee(session: CnbSession, repo: String, number: String, username: String) = cnbCall {
        clients.generatedApi(session, IssuesApi::class.java)
            .postIssueAssignees(repo, number, ApiPostIssueAssigneesForm(assignees = listOf(username)))
    }

    suspend fun pullLabels(session: CnbSession, repo: String, number: Int): List<ApiLabel> = cnbCall {
        clients.generatedApi(session, PullsApi::class.java).listPullLabels(repo, number, pageSize = 100)
    }

    suspend fun addPullLabel(session: CnbSession, repo: String, number: String, name: String): ApiLabel = cnbCall {
        clients.generatedApi(session, PullsApi::class.java)
            .postPullLabels(repo, number, ApiPostPullLabelsForm(labels = listOf(name)))
    }

    suspend fun removePullLabel(session: CnbSession, repo: String, number: String, name: String) = cnbCall {
        clients.generatedApi(session, PullsApi::class.java).deletePullLabel(repo, number, name)
    }

    suspend fun addPullReviewer(session: CnbSession, repo: String, number: String, username: String) = cnbCall {
        clients.generatedApi(session, PullsApi::class.java)
            .postPullReviewers(repo, number, ApiPostPullReviewersForm(reviewers = listOf(username)))
    }

    suspend fun createPull(
        session: CnbSession,
        repo: String,
        title: String,
        head: String,
        base: String,
        body: String?,
    ): ApiPull = cnbCall {
        clients.generatedApi(session, PullsApi::class.java).postPull(
            repo,
            ApiPullCreationForm(title = title, head = head, base = base, body = body),
        )
    }
}
