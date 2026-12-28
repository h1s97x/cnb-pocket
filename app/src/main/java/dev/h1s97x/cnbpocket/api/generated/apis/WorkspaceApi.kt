package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoStartWorkspaceReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoStartWorkspaceResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceDeleteReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceDeleteResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceDetailResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceListResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceStopReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceStopResult

interface WorkspaceApi {
    /**
     * POST workspace/delete
     * 删除我的云原生开发环境。Delete my workspace.
     * 删除指定的云原生开发环境及关联资源。 Delete the specified cloud-native development environment and associated resources. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:rw
     * Responses:
     *  - 200: OK
     *
     * @param request 请求参数。Request params.
     * @return [DtoWorkspaceDeleteResult]
     */
    @POST("workspace/delete")
    suspend fun deleteWorkspace(@Body request: DtoWorkspaceDeleteReq): DtoWorkspaceDeleteResult

    /**
     * GET {repo}/-/workspace/detail/{sn}
     * 获取云原生开发地址。Get workspace access URL.
     * 根据流水线 SN 查询云原生开发环境的访问地址。 Query the workspace access URL by pipeline SN. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-detail:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param sn 构建号。SN.
     * @return [DtoWorkspaceDetailResult]
     */
    @GET("{repo}/-/workspace/detail/{sn}")
    suspend fun getWorkspaceDetail(@Path("repo", encoded = true) repo: kotlin.String, @Path("sn") sn: kotlin.String): DtoWorkspaceDetailResult

    /**
     * GET workspace/list
     * 获取我的云原生开发环境列表。List my workspaces.
     * 分页查询当前用户的所有云原生开发环境。 Paginate all cloud-native development environments of the current user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param branch Git分支名，例如 \&quot;main\&quot;。Git branch name, e.g. \&quot;main\&quot; (optional)
     * @param end 查询结束时间。Query end time. format YYYY-MM-DD HH:mm:ssZZ, e.g. 2024-12-01 00:00:00+0800 (optional)
     * @param page 分页页码，默认1。Pagination page number, default(1) (optional)
     * @param pageSize 分页页大小，默认20，最大100。Pagination page size, default(20), max(100) (optional)
     * @param slug 仓库路径，例如 \&quot;groupname/reponame\&quot;。Repository path, e.g. \&quot;groupname/reponame\&quot; (optional)
     * @param start 查询开始时间。Query start time. format YYYY-MM-DD HH:mm:ssZZ, e.g. 2024-12-01 00:00:00+0800 (optional)
     * @param status 开发环境状态，running: 开发环境已启动，closed：开发环境已关闭。Workspace status: \&quot;running\&quot; for started, \&quot;closed\&quot; for stopped. (optional)
     * @return [DtoWorkspaceListResult]
     */
    @GET("workspace/list")
    suspend fun listWorkspaces(@Query("branch") branch: kotlin.String? = null, @Query("end") end: kotlin.String? = null, @Query("page") page: kotlin.Int? = null, @Query("page_size") pageSize: kotlin.Int? = null, @Query("slug") slug: kotlin.String? = null, @Query("start") start: kotlin.String? = null, @Query("status") status: kotlin.String? = null): DtoWorkspaceListResult

    /**
     * POST {repo}/-/workspace/start
     * 启动云原生开发。Start cloud-native development.
     * 已存在环境则直接打开，否则重新创建。 If the environment already exists, open it directly; otherwise, recreate it. Opens existing env or creates a new one. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-trigger:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库完整路径。Full repository path.
     * @param request 启动工作空间参数。StartWorkspace params.
     * @return [DtoStartWorkspaceResult]
     */
    @POST("{repo}/-/workspace/start")
    suspend fun startWorkspace(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoStartWorkspaceReq): DtoStartWorkspaceResult

    /**
     * POST workspace/stop
     * 停止/关闭我的云原生开发环境。Stop/close my workspace.
     * 停止或关闭指定的云原生开发环境。 Stop or close the specified cloud-native development environment. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:rw
     * Responses:
     *  - 200: OK
     *
     * @param request 请求参数。Request params.
     * @return [DtoWorkspaceStopResult]
     */
    @POST("workspace/stop")
    suspend fun workspaceStop(@Body request: DtoWorkspaceStopReq): DtoWorkspaceStopResult

}
