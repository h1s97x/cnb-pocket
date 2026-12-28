package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.api.generated.apis.MembersApi
import dev.h1s97x.cnbpocket.api.generated.apis.MissionsApi
import dev.h1s97x.cnbpocket.api.generated.apis.OrganizationsApi
import dev.h1s97x.cnbpocket.api.generated.apis.RegistriesApi
import dev.h1s97x.cnbpocket.api.generated.models.DtoMissions4User
import dev.h1s97x.cnbpocket.api.generated.models.DtoOrganizationAccess
import dev.h1s97x.cnbpocket.api.generated.models.DtoPackage
import dev.h1s97x.cnbpocket.api.generated.models.DtoRegistry4User
import dev.h1s97x.cnbpocket.api.generated.models.DtoUsersWithAccessLevelInSlug
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession

class GeneratedOrgRepository(private val clients: CnbClientFactory) {
    suspend fun topGroups(session: CnbSession): List<DtoOrganizationAccess> = cnbCall {
        clients.generatedApi(session, OrganizationsApi::class.java).listTopGroups(pageSize = 50)
    }

    suspend fun members(session: CnbSession, slug: String): List<DtoUsersWithAccessLevelInSlug> = cnbCall {
        clients.generatedApi(session, MembersApi::class.java).listMembersOfGroup(slug, pageSize = 50)
    }

    suspend fun registries(session: CnbSession, slug: String): List<DtoRegistry4User> = cnbCall {
        clients.generatedApi(session, RegistriesApi::class.java).getGroupSubRegistries(slug, pageSize = 50L)
    }

    suspend fun packages(session: CnbSession, slug: String): List<DtoPackage> = cnbCall {
        clients.generatedApi(session, RegistriesApi::class.java)
            .listPackages(slug, type = RegistriesApi.TypeListPackages.all, pageSize = 50)
    }

    suspend fun missions(session: CnbSession, slug: String): List<DtoMissions4User> = cnbCall {
        clients.generatedApi(session, MissionsApi::class.java).getGroupSubMissions(slug, pageSize = 50L)
    }
}
