package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoNpcActionListResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoNpcCommitListResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoNpcPrListResult

interface NpcObservabilityApi {
    /**
     * GET {repo}/-/npc-observability/actions
     * 查询 NPC 调用记录。List NPC actions.
     * 查询当前仓库内通过 @ 唤起 NPC 的调用记录，含已分发 / 被忽略 / 分发失败三类状态。仅仓库成员（Reporter 及以上）可访问。 Query NPC invocations in the repository, including dispatched / ignored / failed states. Only repository members (Reporter+) can access. 时间窗 start_time/end_time 默认最近 7 天，跨度 ≤ 90 天；page_size 默认 20，最大 100；仅 page&#x3D;1 返回 total，翻页 total&#x3D;0。 Time window defaults to last 7 days with span ≤ 90 days; page_size default 20, max 100; total returned only when page&#x3D;1. 访问令牌调用此接口需包含以下权限。Required permissions for access token. repo-cnb-history:r 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-history:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param endTime 结束时间，ISO8601 格式，默认当前时间；与 start_time 跨度 ≤ 90 天。End time in ISO8601, default now. Range &lt;&#x3D; 90 days. (optional)
     * @param event 事件类型，仅支持 \&quot;issue.comment@npc\&quot; 与 \&quot;pull_request.comment@npc\&quot;。Event type. (optional)
     * @param npcName NPC 角色名。NPC role name. (optional)
     * @param npcSlug NPC 仓库 slug。NPC repo slug. (optional)
     * @param page 分页页码，默认 1；仅 page&#x3D;1 返回 total，翻页 total&#x3D;0。Pagination page number, default(1); total only returned when page&#x3D;1. (optional)
     * @param pageSize 分页页大小，默认 20，最大 100。Pagination page size, default(20), max(100). (optional)
     * @param startTime 起始时间，ISO8601 格式，例如 \&quot;2026-06-10T00:00:00Z\&quot;，默认 7 天前。Start time in ISO8601, default 7 days ago. (optional)
     * @param triggerUsername 评论作者用户名。Comment author username. (optional)
     * @return [DtoNpcActionListResult]
     */
    @GET("{repo}/-/npc-observability/actions")
    suspend fun npcObservabilityActions(@Path("repo", encoded = true) repo: kotlin.String, @Query("end_time") endTime: kotlin.String? = null, @Query("event") event: kotlin.String? = null, @Query("npc_name") npcName: kotlin.String? = null, @Query("npc_slug") npcSlug: kotlin.String? = null, @Query("page") page: kotlin.Int? = null, @Query("page_size") pageSize: kotlin.Int? = null, @Query("start_time") startTime: kotlin.String? = null, @Query("trigger_username") triggerUsername: kotlin.String? = null): DtoNpcActionListResult

    /**
     * GET {repo}/-/npc-observability/commits
     * 查询 NPC push 记录。List NPC commit pushes.
     * 查询当前仓库内由 NPC 触发的 push 事件。仅仓库成员（Reporter 及以上）可访问。 Query push events triggered by NPCs in the repository. Only repository members (Reporter+) can access. 时间窗 start_time/end_time 默认最近 7 天，跨度 ≤ 90 天；page_size 默认 20，最大 100；仅 page&#x3D;1 返回 total，翻页 total&#x3D;0。 Time window defaults to last 7 days with span ≤ 90 days; page_size default 20, max 100; total returned only when page&#x3D;1. 访问令牌调用此接口需包含以下权限。Required permissions for access token. repo-cnb-history:r 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-history:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param endTime 结束时间，ISO8601 格式，默认当前；与 start_time 跨度 ≤ 90 天。End time in ISO8601, default now. Range &lt;&#x3D; 90 days. (optional)
     * @param npcName NPC 角色名。NPC role name. (optional)
     * @param npcSlug NPC 仓库 slug。NPC repo slug. (optional)
     * @param page 分页页码，默认 1；仅 page&#x3D;1 返回 total，翻页 total&#x3D;0。Pagination page number, default(1); total only returned when page&#x3D;1. (optional)
     * @param pageSize 分页页大小，默认 20，最大 100。Pagination page size, default(20), max(100). (optional)
     * @param startTime 起始时间，ISO8601 格式，默认 7 天前。Start time in ISO8601, default 7 days ago. (optional)
     * @return [DtoNpcCommitListResult]
     */
    @GET("{repo}/-/npc-observability/commits")
    suspend fun npcObservabilityCommits(@Path("repo", encoded = true) repo: kotlin.String, @Query("end_time") endTime: kotlin.String? = null, @Query("npc_name") npcName: kotlin.String? = null, @Query("npc_slug") npcSlug: kotlin.String? = null, @Query("page") page: kotlin.Int? = null, @Query("page_size") pageSize: kotlin.Int? = null, @Query("start_time") startTime: kotlin.String? = null): DtoNpcCommitListResult

    /**
     * GET {repo}/-/npc-observability/prs
     * 查询 NPC 提交的 PR。List PRs by NPC.
     * 查询当前仓库内由 NPC 提交的 PR，一行一个 PR，state 反映当前状态（open / merged / closed）。仅仓库成员（Reporter 及以上）可访问。 Query PRs submitted by NPCs in the repository, one row per PR. state field reflects current state (open / merged / closed). Only repository members (Reporter+) can access. 时间窗按 PR 创建时间过滤，默认最近 7 天，跨度 ≤ 90 天；page_size 默认 20，最大 100；仅 page&#x3D;1 返回 total，翻页 total&#x3D;0。 Time window filters by PR creation time, defaults to last 7 days with span ≤ 90 days. page_size default 20, max 100; total returned only when page&#x3D;1. 访问令牌调用此接口需包含以下权限。Required permissions for access token. repo-cnb-history:r 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-cnb-history:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param endTime 结束时间，按 PR 创建时间过滤；与 start_time 跨度 ≤ 90 天。End time. (optional)
     * @param npcName NPC 角色名。NPC role name. (optional)
     * @param npcSlug NPC 仓库 slug。NPC repo slug. (optional)
     * @param page 分页页码，默认 1；仅 page&#x3D;1 返回 total，翻页 total&#x3D;0。Pagination page number, default(1); total only returned when page&#x3D;1. (optional)
     * @param pageSize 分页页大小，默认 20，最大 100。Pagination page size, default(20), max(100). (optional)
     * @param startTime 起始时间，按 PR 创建时间过滤。Start time, filter by PR creation time. (optional)
     * @param state PR 状态：open / merged / closed。PR state. (optional)
     * @return [DtoNpcPrListResult]
     */
    @GET("{repo}/-/npc-observability/prs")
    suspend fun npcObservabilityPrs(@Path("repo", encoded = true) repo: kotlin.String, @Query("end_time") endTime: kotlin.String? = null, @Query("npc_name") npcName: kotlin.String? = null, @Query("npc_slug") npcSlug: kotlin.String? = null, @Query("page") page: kotlin.Int? = null, @Query("page_size") pageSize: kotlin.Int? = null, @Query("start_time") startTime: kotlin.String? = null, @Query("state") state: kotlin.String? = null): DtoNpcPrListResult

}
