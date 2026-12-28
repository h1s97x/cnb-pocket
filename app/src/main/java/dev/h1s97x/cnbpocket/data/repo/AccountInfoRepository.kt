package dev.h1s97x.cnbpocket.data.repo

import dev.h1s97x.cnbpocket.api.generated.apis.UsersApi
import dev.h1s97x.cnbpocket.api.generated.models.ApiGPGPublicKey
import dev.h1s97x.cnbpocket.api.generated.models.DtoTokenIntrospection
import dev.h1s97x.cnbpocket.api.generated.models.DtoUserEmails
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession

class AccountInfoRepository(private val clients: CnbClientFactory) {
    suspend fun emails(session: CnbSession): DtoUserEmails = cnbCall {
        clients.generatedApi(session, UsersApi::class.java).listEmail()
    }

    suspend fun gpgKeys(session: CnbSession): ApiGPGPublicKey = cnbCall {
        clients.generatedApi(session, UsersApi::class.java).listGPGKeys()
    }

    suspend fun tokenInfo(session: CnbSession): DtoTokenIntrospection = cnbCall {
        clients.generatedApi(session, UsersApi::class.java).whoAmI()
    }
}
