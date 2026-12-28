package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.api.generated.apis.WorkspaceApi
import dev.h1s97x.cnbpocket.api.generated.models.DtoStartWorkspaceReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoStartWorkspaceResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceDeleteReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceDeleteResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceDetailResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceListResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceStopReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceStopResult
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession

class WorkspaceRepository(private val clients: CnbClientFactory) {
    suspend fun list(session: CnbSession): DtoWorkspaceListResult = cnbCall {
        clients.generatedApi(session, WorkspaceApi::class.java).listWorkspaces(pageSize = 50)
    }

    suspend fun start(session: CnbSession, repo: String, branch: String?): DtoStartWorkspaceResult = cnbCall {
        clients.generatedApi(session, WorkspaceApi::class.java)
            .startWorkspace(repo, DtoStartWorkspaceReq(branch = branch))
    }

    suspend fun stop(session: CnbSession, sn: String): DtoWorkspaceStopResult = cnbCall {
        clients.generatedApi(session, WorkspaceApi::class.java)
            .workspaceStop(DtoWorkspaceStopReq(sn = sn))
    }

    suspend fun delete(session: CnbSession, sn: String): DtoWorkspaceDeleteResult = cnbCall {
        clients.generatedApi(session, WorkspaceApi::class.java)
            .deleteWorkspace(DtoWorkspaceDeleteReq(sn = sn))
    }

    suspend fun detail(session: CnbSession, repo: String, sn: String): DtoWorkspaceDetailResult = cnbCall {
        clients.generatedApi(session, WorkspaceApi::class.java).getWorkspaceDetail(repo, sn)
    }
}
