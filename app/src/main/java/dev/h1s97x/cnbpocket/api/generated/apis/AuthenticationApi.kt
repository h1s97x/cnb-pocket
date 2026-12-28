package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoIDTokenRequest
import dev.h1s97x.cnbpocket.api.generated.models.DtoIDTokenResponse

interface AuthenticationApi {
    /**
     * POST {repo}/-/id_token
     * 用 cnb_token 兑换 id_token, 仅允许流水线 token（oci 渠道）
     * 用 cnb_token 兑换 id_token, 仅允许流水线 token（oci 渠道） Exchange cnb_token for id_token, only allow pipeline token (oci channel) 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param request Audience 请求体。Registry information.
     * @return [DtoIDTokenResponse]
     */
    @POST("{repo}/-/id_token")
    suspend fun exchangeOidcIDToken(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoIDTokenRequest): DtoIDTokenResponse

}
