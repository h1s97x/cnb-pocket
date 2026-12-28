package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiCodeIssueDetail
import dev.h1s97x.cnbpocket.api.generated.models.ApiCodeIssueListData
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError

interface RepoCodeIssueApi {
    /**
     * GET {slug}/-/code/issues/{record_id}
     * 获取代码扫描问题详情。Get code scan issue details.
     * 根据问题记录 ID 获取源码扫描问题的详细信息，包括问题位置、责任人、规则描述及修复建议等。 Get detailed information of a source code scanning issue by record ID, including issue location, responsible person, rule description, and fix suggestions. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 400: 请求参数错误。Invalid request parameters.
     *  - 404: Not Found
     *  - 500: 服务器内部错误。Internal server error.
     *
     * @param slug 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param recordId 源码扫描问题记录ID。Source code scan issue record ID.
     * @return [ApiCodeIssueDetail]
     */
    @GET("{slug}/-/code/issues/{record_id}")
    suspend fun getCodeIssueDetailOpenAPI(@Path("slug") slug: kotlin.String, @Path("record_id") recordId: kotlin.Long): ApiCodeIssueDetail

    /**
     * GET {slug}/-/code/issues
     * 查询代码扫描问题列表。List code scan issues.
     * 分页查询指定仓库的源码扫描问题列表。支持按问题规则（issue_rule）和严重程度（risk_level）筛选。返回问题标题、位置、严重程度等信息。 Paginate the source code scanning issue list of the specified repository. Supports filtering by issue rule (issue_rule) and severity level (risk_level). Returns issue title, location, severity, and other info. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 400: 请求参数错误。Invalid request parameters.
     *  - 500: 服务器内部错误。Internal server error.
     *
     * @param slug 不带.git后缀的仓库名称。格式：&#x60;组织名称/仓库名称&#x60;。Repository name without .git suffix. Format: &#x60;org/repo&#x60;.
     * @param issueRule 问题规则，用于筛选特定类型的问题。示例值：&#x60;critical-risk&#x60;, &#x60;LIC_CRITICAL&#x60;, &#x60;VUL_CRITICAL&#x60; (optional)
     * @param riskLevel 严重程度，用于筛选特定风险等级的问题。枚举值：&#x60;info&#x60;, &#x60;warning&#x60;, &#x60;error&#x60;, &#x60;fatal&#x60;, &#x60;all&#x60; (optional)
     * @param page 分页页码。Page number. (optional, default to 1)
     * @param pageSize 分页页大小。Page size. (optional, default to 10)
     * @return [ApiCodeIssueListData]
     */
    @GET("{slug}/-/code/issues")
    suspend fun listCodeIssueOpenAPI(@Path("slug") slug: kotlin.String, @Query("issue_rule") issueRule: kotlin.String? = null, @Query("risk_level") riskLevel: kotlin.String? = null, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): ApiCodeIssueListData

}
