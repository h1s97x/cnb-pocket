package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiRepoContribSimply
import dev.h1s97x.cnbpocket.api.generated.models.ApiRepoContribTrend
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError

interface RepoContributorApi {
    /**
     * GET {slug}/-/contributor/simply
     * 查询贡献者缩略信息。Get contributor brief info.
     * 查询仓库贡献者排名前 1000 的缩略统计信息。通过 &#x60;limit&#x60; 参数控制返回数量（默认 15，最大 1000），通过 &#x60;keyword&#x60; 参数按用户名或邮箱模糊搜索。 Query brief statistics for the top 1000 repository contributors. Supports limiting the returned count via &#x60;limit&#x60; (default 15, max 1000). Supports fuzzy search by username or email via &#x60;keyword&#x60;. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param slug 仓库标识符。格式：&#x60;组织名称/仓库名称&#x60;. Repository identifier. Format: &#x60;org_name/repo_name&#x60;
     * @param limit 查询结果数量限制，当limit小于0时，默认为15。格式：[0,1000] (optional, default to 15)
     * @param excludeExternalUsers 是否排除外部用户。示例值：&#x60;true&#x60;,&#x60;false&#x60; (optional, default to false)
     * @param keyword 按用户名或邮箱模糊搜索。Fuzzy search by username or email. (optional)
     * @return [ApiRepoContribSimply]
     */
    @GET("{slug}/-/contributor/simply")
    suspend fun getRepoContributorSimply(@Path("slug") slug: kotlin.String, @Query("limit") limit: kotlin.Int? = 15, @Query("exclude_external_users") excludeExternalUsers: kotlin.Boolean? = false, @Query("keyword") keyword: kotlin.String? = null): ApiRepoContribSimply

    /**
     * GET {slug}/-/contributor/trend
     * 查询贡献者趋势数据。Get contributor trend data.
     * 查询仓库贡献者排名前 100 的详细趋势数据。通过 &#x60;limit&#x60; 参数控制返回数量（默认 15，最大 100），通过 &#x60;exclude_external_users&#x60; 参数排除外部用户。 Get detailed trend data of the top 100 repository contributors. Supports controlling the number of results via the &#x60;limit&#x60; parameter (default 15, max 100). Use &#x60;exclude_external_users&#x60; to exclude external users. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-code:r
     * Responses:
     *  - 200: OK
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param slug 仓库标识符。格式：&#x60;组织名称/仓库名称&#x60;. Repository identifier. Format: &#x60;org_name/repo_name&#x60;
     * @param limit 查询结果数量限制，当limit小于0时，默认为15。格式：[0,100] (optional, default to 15)
     * @param excludeExternalUsers 是否排除外部用户。示例值：&#x60;true&#x60;,&#x60;false&#x60; (optional, default to false)
     * @return [ApiRepoContribTrend]
     */
    @GET("{slug}/-/contributor/trend")
    suspend fun getRepoContributorTrend(@Path("slug") slug: kotlin.String, @Query("limit") limit: kotlin.Int? = 15, @Query("exclude_external_users") excludeExternalUsers: kotlin.Boolean? = false): ApiRepoContribTrend

}
