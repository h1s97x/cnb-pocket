package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoRunnerQueryResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoRunnerSetActiveReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoRunnerSetActiveResult

interface RunnersApi {
    /**
     * GET {slug}/-/runners
     * 查询组织下 Runner 列表。List runners of a group.
     * 分页查询指定根组织下的自托管 Runner 列表。 Paginate the self-hosted runner list under the specified root group. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 根组织 slug。Root organization slug.
     * @param isActive 是否激活：true/false。Active: true/false. (optional)
     * @param labels Runner 标签，多个用逗号分隔 (optional)
     * @param page 页码，默认 1。Page number, default 1. (optional)
     * @param pageSize 每页数量，默认 10。Page size, default 10. (optional)
     * @param runnerId 自托管 Runner ID，精确匹配（单个）。 Self-hosted runner ID, exact match (single). (optional)
     * @return [DtoRunnerQueryResult]
     */
    @GET("{slug}/-/runners")
    suspend fun listRunners(@Path("slug") slug: kotlin.String, @Query("isActive") isActive: kotlin.String? = null, @Query("labels") labels: kotlin.String? = null, @Query("page") page: kotlin.Int? = null, @Query("pageSize") pageSize: kotlin.Int? = null, @Query("runnerId") runnerId: kotlin.String? = null): DtoRunnerQueryResult

    /**
     * PUT {slug}/-/runners/{runnerId}/active
     * 启用/禁用构建节点。Enable or disable a self-hosted runner.
     * 启用或禁用指定根组织下的自托管构建节点（自定义构建机）。 Enable or disable a self-hosted runner of the root group. 幂等：重复调用返回相同结果，调用方无需先查询当前状态。Idempotent: repeated calls return the same result; no need to query the current state first. 仅根组织可调用；仅自托管 Runner 可按 selfHostedId 定位。Root group only; only self-hosted runners are addressable. 禁用后该节点不再参与后续调度，已在执行的构建不受影响。A disabled runner stops receiving new builds; running builds are unaffected. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *  - 400: 参数非法（isActive 必须为布尔）。Invalid argument (isActive must be a boolean).
     *  - 403: 非根组织 / 非 Master / scope 不足。Forbidden.
     *  - 404: 节点不存在或不属于当前组织。Not found in this group.
     *
     * @param slug 根组织 slug。Root organization slug.
     * @param runnerId Runner ID（即 selfHostedId）。Runner ID (selfHostedId).
     * @param request 启用状态。Active state.
     * @return [DtoRunnerSetActiveResult]
     */
    @PUT("{slug}/-/runners/{runnerId}/active")
    suspend fun setRunnerActive(@Path("slug") slug: kotlin.String, @Path("runnerId") runnerId: kotlin.String, @Body request: DtoRunnerSetActiveReq): DtoRunnerSetActiveResult

}
