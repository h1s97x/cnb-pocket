package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.api.generated.apis.BadgeApi
import dev.h1s97x.cnbpocket.api.generated.apis.GitSettingsApi
import dev.h1s97x.cnbpocket.api.generated.apis.MembersApi
import dev.h1s97x.cnbpocket.api.generated.apis.MissionsApi
import dev.h1s97x.cnbpocket.api.generated.apis.RegistriesApi
import dev.h1s97x.cnbpocket.api.generated.apis.RunnersApi
import dev.h1s97x.cnbpocket.api.generated.models.ApiBranchProtection
import dev.h1s97x.cnbpocket.api.generated.models.DtoCreateMissionReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoRunnerSetActiveReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoUpdateMembersRequest
import dev.h1s97x.cnbpocket.api.generated.models.DtoUploadBadgeReq
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession

class GeneratedAdminRepository(private val clients: CnbClientFactory) {
    suspend fun branchProtections(session: CnbSession, repo: String): List<ApiBranchProtection> = cnbCall {
        clients.generatedApi(session, GitSettingsApi::class.java).listBranchProtections(repo)
    }

    suspend fun addBranchProtection(session: CnbSession, repo: String, rule: String, statusChecks: Boolean) = cnbCall {
        clients.generatedApi(session, GitSettingsApi::class.java)
            .postBranchProtection(repo, ApiBranchProtection(rule = rule, requiredStatusChecks = statusChecks))
    }

    suspend fun deleteBranchProtection(session: CnbSession, repo: String, id: String) = cnbCall {
        clients.generatedApi(session, GitSettingsApi::class.java).deleteBranchProtection(repo, id)
    }

    suspend fun addGroupMember(session: CnbSession, group: String, username: String, accessLevel: String) = cnbCall {
        clients.generatedApi(session, MembersApi::class.java)
            .addMembersOfGroup(group, username, DtoUpdateMembersRequest(accessLevel = accessLevel))
    }

    suspend fun removeGroupMember(session: CnbSession, group: String, username: String) = cnbCall {
        clients.generatedApi(session, MembersApi::class.java).deleteMembersOfGroup(group, username)
    }

    suspend fun deletePackage(session: CnbSession, slug: String, type: String, name: String) = cnbCall {
        clients.generatedApi(session, RegistriesApi::class.java).deletePackage(slug, type, name)
    }

    suspend fun deleteRegistry(session: CnbSession, registry: String) = cnbCall {
        clients.generatedApi(session, RegistriesApi::class.java).deleteRegistry(registry)
    }

    suspend fun uploadBadge(
        session: CnbSession,
        repo: String,
        key: String,
        message: String,
        sha: String,
    ) = cnbCall {
        clients.generatedApi(session, BadgeApi::class.java)
            .uploadBadge(repo, DtoUploadBadgeReq(key = key, message = message, sha = sha))
    }

    suspend fun setRunnerActive(session: CnbSession, slug: String, runnerId: String, active: Boolean) = cnbCall {
        clients.generatedApi(session, RunnersApi::class.java)
            .setRunnerActive(slug, runnerId, DtoRunnerSetActiveReq(isActive = active))
    }

    suspend fun createMission(session: CnbSession, slug: String, name: String) = cnbCall {
        clients.generatedApi(session, MissionsApi::class.java)
            .createMission(slug, DtoCreateMissionReq(name = name))
    }

    suspend fun deleteMission(session: CnbSession, mission: String) = cnbCall {
        clients.generatedApi(session, MissionsApi::class.java).deleteMission(mission)
    }
}
