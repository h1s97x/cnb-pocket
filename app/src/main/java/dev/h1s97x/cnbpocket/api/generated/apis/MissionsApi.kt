package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoCreateMissionReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoMissionPostViewReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoMissionView
import dev.h1s97x.cnbpocket.api.generated.models.DtoMissionViewConfig
import dev.h1s97x.cnbpocket.api.generated.models.DtoMissions4User

interface MissionsApi {
    /**
     * POST {slug}/-/missions
     * 创建任务集。Create a mission.
     * 在指定组织下创建一个新的任务集，需关联至少一个仓库。 Create a new mission under the specified organization. At least one repository must be associated. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:rw
     * Responses:
     *  - 201: Created
     *
     * @param slug 组织路径。Group slug.
     * @param request 任务集信息。Mission information.
     * @return [Unit]
     */
    @POST("{slug}/-/missions")
    suspend fun createMission(@Path("slug") slug: kotlin.String, @Body request: DtoCreateMissionReq)

    /**
     * DELETE {mission}
     * 删除指定任务集。Delete the specified mission.
     * 删除指定的任务集及其关联数据。 Delete the specified mission and all its associated data. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-delete:rw
     * Responses:
     *  - 200: OK
     *
     * @param mission 任务集路径。Mission path.
     * @param xCnbIdentityTicket 微信身份验证票据，首次请求不传会返回新票据。WeChat auth ticket, will return new ticket if not provided in first request. (optional)
     * @return [Unit]
     */
    @DELETE("{mission}")
    suspend fun deleteMission(@Path("mission") mission: kotlin.String, @Header("x-cnb-identity-ticket") xCnbIdentityTicket: kotlin.String? = null)


    /**
    * enum for parameter filterType
    */
    @Serializable
    enum class FilterTypeGetGroupSubMissions(val value: kotlin.String) {
        @SerialName(value = "private") `private`("private"),
        @SerialName(value = "public") `public`("public")
    }


    /**
    * enum for parameter orderBy
    */
    @Serializable
    enum class OrderByGetGroupSubMissions(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "name") Name("name")
    }


    /**
    * enum for parameter descendant
    */
    @Serializable
    enum class DescendantGetGroupSubMissions(val value: kotlin.String) {
        @SerialName(value = "all") all("all"),
        @SerialName(value = "sub") sub("sub"),
        @SerialName(value = "grand") grand("grand")
    }

    /**
     * GET {slug}/-/missions
     * 查询我的任务集。List my missions.
     * 查询用户在指定组织下有权限查看的所有任务集。 Query all missions that the user has permission to see under the specific organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 组织 slug。Organization slug.
     * @param page 页码。Page number. (optional, default to 1L)
     * @param pageSize 每页数量。Number of items per page. (optional, default to 10L)
     * @param filterType 任务集类型。Mission type. (optional)
     * @param orderBy 排序类型，默认created_at。Sort order, default created_at. (optional)
     * @param desc 排序顺序。Sort order. (optional, default to true)
     * @param descendant 查询范围:全部/当前组织/子组织仓库。Query scope: all/current org/sub-org repos. (optional)
     * @param search 搜索关键字。Search keyword. (optional)
     * @return [kotlin.collections.List<DtoMissions4User>]
     */
    @GET("{slug}/-/missions")
    suspend fun getGroupSubMissions(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Long? = 1L, @Query("page_size") pageSize: kotlin.Long? = 10L, @Query("filter_type") filterType: FilterTypeGetGroupSubMissions? = null, @Query("order_by") orderBy: OrderByGetGroupSubMissions? = null, @Query("desc") desc: kotlin.Boolean? = true, @Query("descendant") descendant: DescendantGetGroupSubMissions? = null, @Query("search") search: kotlin.String? = null): kotlin.collections.List<DtoMissions4User>

    /**
     * GET {mission}/-/mission/view
     * 查询任务集视图配置信息。Get mission view config.
     * 获取指定任务集视图的详细配置信息。 Get detailed configuration of a specific mission view. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param mission 任务集路径。Mission slug.
     * @param id 视图ID。View ID.
     * @return [DtoMissionViewConfig]
     */
    @GET("{mission}/-/mission/view")
    suspend fun getMissionViewConfig(@Path("mission") mission: kotlin.String, @Query("id") id: kotlin.String): DtoMissionViewConfig

    /**
     * GET {mission}/-/mission/view-list
     * 获取任务集视图列表。Get view list of a mission.
     * 获取任务集下所有视图的列表。 Get the list of all views under the mission. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param mission 任务集路径。Mission slug.
     * @return [kotlin.collections.List<DtoMissionView>]
     */
    @GET("{mission}/-/mission/view-list")
    suspend fun getMissionViewList(@Path("mission") mission: kotlin.String): kotlin.collections.List<DtoMissionView>

    /**
     * POST {mission}/-/mission/view
     * 设置任务集视图配置信息。Set mission view config.
     * 保存指定任务集视图的配置信息。 Save the configuration of a specific mission view. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param mission 任务集路径。Mission slug.
     * @param request 参数。Params.
     * @return [Unit]
     */
    @POST("{mission}/-/mission/view")
    suspend fun postMissionViewConfig(@Path("mission") mission: kotlin.String, @Body request: DtoMissionViewConfig)

    /**
     * POST {mission}/-/mission/view-list
     * 排序任务集视图。Sort mission view list.
     * 调整任务集视图的显示排序。 Adjust the display order of mission views. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param mission 任务集路径。Mission slug.
     * @param request 参数。Params.
     * @return [Unit]
     */
    @POST("{mission}/-/mission/view-list")
    suspend fun postMissionViewList(@Path("mission") mission: kotlin.String, @Body request: DtoMissionPostViewReq)

    /**
     * PUT {mission}/-/mission/view-list
     * 更新任务集视图。Update mission view.
     * 添加或修改任务集视图的配置。 Add or modify the configuration of a mission view. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param mission 任务集路径。Mission slug.
     * @param request 参数。Params.
     * @return [Unit]
     */
    @PUT("{mission}/-/mission/view-list")
    suspend fun putMissionViewList(@Path("mission") mission: kotlin.String, @Body request: DtoMissionView)

}
