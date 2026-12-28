package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DieWebErr
import dev.h1s97x.cnbpocket.api.generated.models.HandlerMissionFilterFrom
import dev.h1s97x.cnbpocket.api.generated.models.WebMissionField
import dev.h1s97x.cnbpocket.api.generated.models.WebMissionResources

interface MissionResourcesApi {
    /**
     * GET {mission}/-/mission-resource/fields
     * 获取任务集属性。Get mission fields.
     * 获取任务集中可用于筛选和展示的字段列表（固定字段 + 自定义属性）。 Get the list of fields available for filtering and display in the mission (fixed fields + custom properties). 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:r
     * Responses:
     *  - 200: 筛选字段。Filter fields.
     *  - 400: Bad Request
     *  - 403: Forbidden
     *  - 500: Internal Server Error
     *
     * @param mission 任务集路径。Mission slug.
     * @param type 资源类型，issues或pull_requests。Resource type, issues or pull_requests.
     * @return [kotlin.collections.List<WebMissionField>]
     */
    @GET("{mission}/-/mission-resource/fields")
    suspend fun listMissionFieldsOpenAPI(@Path("mission") mission: kotlin.String, @Query("type") type: kotlin.String): kotlin.collections.List<WebMissionField>

    /**
     * POST {mission}/-/mission-resource/resources
     * 查询任务集资源列表。Query mission resources.
     * 根据筛选条件查询任务集中的 Issue 或 PR 资源列表，支持游标分页。 Query Issue or PR resources in the mission by filter criteria. Supports cursor-based pagination. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:r
     * Responses:
     *  - 200: OK
     *  - 400: Bad Request
     *  - 403: Forbidden
     *  - 500: Internal Server Error
     *
     * @param mission 任务集路径。Mission slug.
     * @param selectors 筛选参数。Filter parameters.
     * @param cursor 游标分页：传 next_cursor 拉下一页；首页传空。Cursor: next_cursor for next page; empty for 1st. (optional)
     * @return [WebMissionResources]
     */
    @POST("{mission}/-/mission-resource/resources")
    suspend fun listMissionResourcesOpenAPI(@Path("mission") mission: kotlin.String, @Body selectors: HandlerMissionFilterFrom, @Query("cursor") cursor: kotlin.String? = null): WebMissionResources

}
