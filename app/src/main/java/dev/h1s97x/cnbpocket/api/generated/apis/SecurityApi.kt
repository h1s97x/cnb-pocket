package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoRepoSecurityOverview

interface SecurityApi {
    /**
     * GET {repo}/-/security/overview
     * 查询仓库安全概览。Get repository security overview.
     * 获取仓库安全问题概览，包括代码敏感信息、漏洞、Issue 和许可证等维度的统计。 Get repository security overview, including statistics on code sensitivity, vulnerabilities, issues, and licenses. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-security:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 500: Internal Server Error
     *
     * @param repo 仓库名称。Repository name.
     * @param types 类型:code_sensitive,code_vulnerability,code_issue,code_license;空&#x3D;全部。Types: comma-sep;empty&#x3D;all. (optional)
     * @param tab 查询类型下开启或忽略的各风险类型概览数量,可选值：open,ignore,all，默认all。Risk status filter: open, ignore, all; default all. (optional)
     * @return [DtoRepoSecurityOverview]
     */
    @GET("{repo}/-/security/overview")
    suspend fun getRepoSecurityOverview(@Path("repo", encoded = true) repo: kotlin.String, @Query("types") types: kotlin.String? = null, @Query("tab") tab: kotlin.String? = null): DtoRepoSecurityOverview

}
