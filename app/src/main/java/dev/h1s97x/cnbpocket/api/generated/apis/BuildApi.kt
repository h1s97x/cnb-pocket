package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildAiAuditResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildAiRequestDetailResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildAiRequestResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildCommonResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildLogsResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildStageResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoBuildStatusResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoStartBuildReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoStartNpcReq

interface BuildApi {
    /**
     * POST {repo}/-/build/crontab/sync/{branch}
     * 同步分支定时任务。Sync branch crontab tasks.
     * 将指定分支下的定时触发配置同步到构建系统。 Sync the cron trigger configuration under a specific branch to the build system. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-trigger:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param branch 分支名称。Branch.
     * @return [DtoBuildCommonResult]
     */
    @POST("{repo}/-/build/crontab/sync/{branch}")
    suspend fun buildCrontabSync(@Path("repo", encoded = true) repo: kotlin.String, @Path("branch") branch: kotlin.String): DtoBuildCommonResult

    /**
     * DELETE {repo}/-/build/logs/{sn}
     * 删除构建日志。Delete build logs.
     * 根据构建号 SN 删除指定构建的日志内容。 Delete the log content of a build by its SN. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-trigger:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param sn 构建号。SN.
     * @return [DtoBuildCommonResult]
     */
    @DELETE("{repo}/-/build/logs/{sn}")
    suspend fun buildLogsDelete(@Path("repo", encoded = true) repo: kotlin.String, @Path("sn") sn: kotlin.String): DtoBuildCommonResult

    /**
     * GET {repo}/-/build/runner/download/log/{pipelineId}
     * 下载 Runner 日志。Download runner logs.
     * 下载指定流水线的 Runner 运行日志文件。 Download the runner execution log file of a specific pipeline. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-trigger:r
     * Responses:
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param repo 仓库路径。Repo path.
     * @param pipelineId 流水线 ID。Pipeline ID.
     * @return [Unit]
     */
    @GET("{repo}/-/build/runner/download/log/{pipelineId}")
    suspend fun buildRunnerDownloadLog(@Path("repo", encoded = true) repo: kotlin.String, @Path("pipelineId") pipelineId: kotlin.String)

    /**
     * GET {repo}/-/build/logs/ai-audit/{sn}/{pipelineId}
     * 查询 AI 用量汇总。List AI usage by model.
     * 按模型分组统计指定流水线的 token 数、调用次数与消费额度。 Aggregate tokens, request count and consumed credit of a pipeline, grouped by model. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-history:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param sn 构建号。SN.
     * @param pipelineId 流水线 ID。Pipeline ID.
     * @return [DtoBuildAiAuditResult]
     */
    @GET("{repo}/-/build/logs/ai-audit/{sn}/{pipelineId}")
    suspend fun getBuildAiAudit(@Path("repo", encoded = true) repo: kotlin.String, @Path("sn") sn: kotlin.String, @Path("pipelineId") pipelineId: kotlin.String): DtoBuildAiAuditResult

    /**
     * GET {repo}/-/build/logs/ai-request/{sn}/{pipelineId}/{page}
     * 查询 AI 请求明细。List AI requests.
     * 分页查询指定流水线的 AI 请求明细，包含每条请求的模型、token、耗时与状态。 Paginate AI requests of a pipeline, including model, tokens, duration and status of each request. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-history:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param sn 构建号。SN.
     * @param pipelineId 流水线 ID。Pipeline ID.
     * @param page 页码，从 0 开始。Page number, starts from 0.
     * @return [DtoBuildAiRequestResult]
     */
    @GET("{repo}/-/build/logs/ai-request/{sn}/{pipelineId}/{page}")
    suspend fun getBuildAiRequest(@Path("repo", encoded = true) repo: kotlin.String, @Path("sn") sn: kotlin.String, @Path("pipelineId") pipelineId: kotlin.String, @Path("page") page: kotlin.Int): DtoBuildAiRequestResult

    /**
     * GET {repo}/-/build/logs/ai-request-detail/{sn}/{pipelineId}/{requestId}
     * 查询 AI 请求详情。Get AI request detail.
     * 根据请求 ID 查询请求与响应的头与体。 Query request and response headers and bodies by request ID. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-history:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param sn 构建号。SN.
     * @param pipelineId 流水线 ID。Pipeline ID.
     * @param requestId 请求 ID（UUID）。Request ID (UUID).
     * @return [DtoBuildAiRequestDetailResult]
     */
    @GET("{repo}/-/build/logs/ai-request-detail/{sn}/{pipelineId}/{requestId}")
    suspend fun getBuildAiRequestDetail(@Path("repo", encoded = true) repo: kotlin.String, @Path("sn") sn: kotlin.String, @Path("pipelineId") pipelineId: kotlin.String, @Path("requestId") requestId: kotlin.String): DtoBuildAiRequestDetailResult

    /**
     * GET {repo}/-/build/logs
     * 查询构建历史。List build history.
     * 分页查询仓库的构建历史记录，支持按分支、事件、状态、标题等条件筛选。 Paginate the build history of a repository, filterable by branch, event, status, title and more. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-history:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param createTime 起始日期，格式 \&quot;YYYY-MM-DD\&quot;，例如 \&quot;2024-12-01\&quot;。 Start date in \&quot;YYYY-MM-DD\&quot; format, e.g. \&quot;2024-12-01\&quot;. (optional)
     * @param endTime 结束日期，格式 \&quot;YYYY-MM-DD\&quot;，例如 \&quot;2024-12-01\&quot;。End date in \&quot;YYYY-MM-DD\&quot; format, e.g. \&quot;2024-12-01\&quot;. (optional)
     * @param event 事件名称，例如 \&quot;push\&quot;。Event name, e.g. \&quot;push\&quot; (optional)
     * @param page 分页页码，默认1。Pagination page number, default(1) (optional)
     * @param pageSize 分页页大小，默认30，最大100。Pagination page size, default(30), max(100) (optional)
     * @param sha 提交ID。Commit ID. (optional)
     * @param sn 构建序列号，例如 \&quot;cnb-1qa-1i3f5ecau\&quot;。Build SN, e.g. \&quot;cnb-1qa-1i3f5ecau\&quot; (optional)
     * @param sourceRef 源分支名称，例如 \&quot;dev\&quot;。Source branch name, e.g. \&quot;dev\&quot; (optional)
     * @param status 构建状态：\&quot;pending\&quot;、\&quot;success\&quot;、\&quot;error\&quot;、\&quot;cancel\&quot;。Build status: \&quot;pending\&quot;, \&quot;success\&quot;, \&quot;error\&quot;, \&quot;cancel\&quot; (optional)
     * @param targetRef 目标分支名称，例如 \&quot;main\&quot;。Target branch name, e.g. \&quot;main\&quot; (optional)
     * @param title 构建标题关键字；时间范围最多 30 天，默认最近 30 天。Build title keyword; time range up to 30 days, defaulting to the last 30. (optional)
     * @param userId 用户ID。User ID. (optional)
     * @param userName 用户名。Username. (optional)
     * @return [DtoBuildLogsResult]
     */
    @GET("{repo}/-/build/logs")
    suspend fun getBuildLogs(@Path("repo", encoded = true) repo: kotlin.String, @Query("createTime") createTime: kotlin.String? = null, @Query("endTime") endTime: kotlin.String? = null, @Query("event") event: kotlin.String? = null, @Query("page") page: kotlin.Int? = null, @Query("page_size") pageSize: kotlin.Int? = null, @Query("sha") sha: kotlin.String? = null, @Query("sn") sn: kotlin.String? = null, @Query("sourceRef") sourceRef: kotlin.String? = null, @Query("status") status: kotlin.String? = null, @Query("targetRef") targetRef: kotlin.String? = null, @Query("title") title: kotlin.String? = null, @Query("userId") userId: kotlin.String? = null, @Query("userName") userName: kotlin.String? = null): DtoBuildLogsResult

    /**
     * GET {repo}/-/build/logs/stage/{sn}/{pipelineId}/{stageId}
     * 查询阶段详情。Get stage detail.
     * 根据构建号与阶段 ID 查询单个阶段的执行详情和日志。 Query execution details and logs of a single stage by build SN and stage ID. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-trigger:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param sn 构建号。SN.
     * @param pipelineId 流水线 ID。Pipeline ID.
     * @param stageId 阶段 ID。Stage ID.
     * @return [DtoBuildStageResult]
     */
    @GET("{repo}/-/build/logs/stage/{sn}/{pipelineId}/{stageId}")
    suspend fun getBuildStage(@Path("repo", encoded = true) repo: kotlin.String, @Path("sn") sn: kotlin.String, @Path("pipelineId") pipelineId: kotlin.String, @Path("stageId") stageId: kotlin.String): DtoBuildStageResult

    /**
     * GET {repo}/-/build/status/{sn}
     * 查询构建状态。Get build status.
     * 根据构建号 SN 查询单次构建的当前状态与进度。 Query the current status and progress of a single build by its SN. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-trigger:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param sn 构建号。SN.
     * @return [DtoBuildStatusResult]
     */
    @GET("{repo}/-/build/status/{sn}")
    suspend fun getBuildStatus(@Path("repo", encoded = true) repo: kotlin.String, @Path("sn") sn: kotlin.String): DtoBuildStatusResult

    /**
     * POST {repo}/-/npc/start
     * 触发 NPC。Trigger an NPC.
     * 在仓库中触发 api@npc 事件运行指定 NPC，效果同在 Issue/PR 评论中 @NPC，但不上报 NPC 状态、不要求回复。 Run the specified NPC by triggering the api@npc event in the repository. Works like @NPC in Issue/PR comments, but does not report NPC status or require a reply. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-npc-start:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param request NPC 触发参数。NPC trigger params.
     * @return [DtoBuildResult]
     */
    @POST("{repo}/-/npc/start")
    suspend fun npcStart(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoStartNpcReq): DtoBuildResult

    /**
     * POST {repo}/-/build/start
     * 触发构建。Trigger a build.
     * 支持在请求体中指定分支、提交与构建变量，返回构建号与构建链接。 Specify branch, commit and build variables in the request body; returns the build SN and build URL. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-trigger:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param request 构建参数。Build params.
     * @return [DtoBuildResult]
     */
    @POST("{repo}/-/build/start")
    suspend fun startBuild(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoStartBuildReq): DtoBuildResult

    /**
     * POST {repo}/-/build/stop/{sn}
     * 停止构建。Stop a build.
     * 停止正在执行的流水线构建任务。 Stop a running pipeline build task. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-trigger:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param sn 构建号。SN.
     * @return [DtoBuildResult]
     */
    @POST("{repo}/-/build/stop/{sn}")
    suspend fun stopBuild(@Path("repo", encoded = true) repo: kotlin.String, @Path("sn") sn: kotlin.String): DtoBuildResult

}
