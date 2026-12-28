package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.api.generated.apis.BuildApi
import dev.h1s97x.cnbpocket.api.generated.apis.GitApi
import dev.h1s97x.cnbpocket.api.generated.apis.ReleasesApi
import dev.h1s97x.cnbpocket.api.generated.models.ApiCommit
import dev.h1s97x.cnbpocket.api.generated.models.ApiRelease
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoStartBuildReq
import dev.h1s97x.cnbpocket.api.generated.models.GitInternalDtoApiCommitStatus
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession

class GeneratedPlatformRepository(private val clients: CnbClientFactory) {
    suspend fun commits(session: CnbSession, repo: String, sha: String? = null): List<ApiCommit> = cnbCall {
        clients.generatedApi(session, GitApi::class.java).listCommits(repo, sha = sha, pageSize = 30)
    }

    suspend fun commit(session: CnbSession, repo: String, ref: String): ApiCommit = cnbCall {
        clients.generatedApi(session, GitApi::class.java).getCommit(repo, ref)
    }

    suspend fun commitStatuses(session: CnbSession, repo: String, ref: String): List<GitInternalDtoApiCommitStatus> = cnbCall {
        clients.generatedApi(session, GitApi::class.java).getCommitStatuses(repo, ref)
    }

    suspend fun latestRelease(session: CnbSession, repo: String): ApiRelease = cnbCall {
        clients.generatedApi(session, ReleasesApi::class.java).getLatestRelease(repo)
    }

    suspend fun releaseByTag(session: CnbSession, repo: String, tag: String): ApiRelease = cnbCall {
        clients.generatedApi(session, ReleasesApi::class.java).getReleaseByTag(repo, tag)
    }

    suspend fun startBuild(session: CnbSession, repo: String, branch: String): DtoBuildResult = cnbCall {
        clients.generatedApi(session, BuildApi::class.java).startBuild(repo, DtoStartBuildReq(branch = branch))
    }

    suspend fun stopBuild(session: CnbSession, repo: String, sn: String): DtoBuildResult = cnbCall {
        clients.generatedApi(session, BuildApi::class.java).stopBuild(repo, sn)
    }
}
