package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoRepoStarUsers
import dev.h1s97x.cnbpocket.api.generated.models.DtoRepos4User

interface StarringApi {

    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetUserAllStaredRepos(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }


    /**
    * enum for parameter flagsMatch
    */
    @Serializable
    enum class FlagsMatchGetUserAllStaredRepos(val value: kotlin.String) {
        @SerialName(value = "intersection") intersection("intersection"),
        @SerialName(value = "union") union("union")
    }


    /**
    * enum for parameter status
    */
    @Serializable
    enum class StatusGetUserAllStaredRepos(val value: kotlin.String) {
        @SerialName(value = "active") active("active"),
        @SerialName(value = "archived") archived("archived")
    }


    /**
    * enum for parameter orderBy
    */
    @Serializable
    enum class OrderByGetUserAllStaredRepos(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "last_updated_at") last_updated_at("last_updated_at"),
        @SerialName(value = "stared_time") stared_time("stared_time"),
        @SerialName(value = "stars") stars("stars"),
        @SerialName(value = "forks") forks("forks")
    }

    /**
     * GET user/stared-repos
     * 获取 Star 仓库列表。List starred repositories.
     * 分页查询当前用户关注的仓库列表。 Paginate the list of repositories starred by the current user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param search 按仓库筛选。Filter by repositories. (optional)
     * @param flags 仓库类型标记，逗号分隔。Repository type flags, comma separated (optional)
     * @param flagsMatch flags 多值匹配模式。Flags match mode when multiple flags provided (optional, default to FlagsMatch.intersection)
     * @param status 仓库状态。Repository status (optional)
     * @param desc 排序顺序。Ordering. (optional, default to true)
     * @param orderBy 排序字段。Order field. (optional, default to OrderBy.last_updated_at)
     * @return [kotlin.collections.List<DtoRepos4User>]
     */
    @GET("user/stared-repos")
    suspend fun getUserAllStaredRepos(@Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("search") search: kotlin.String? = null, @Query("flags") flags: FlagsGetUserAllStaredRepos? = null, @Query("flags_match") flagsMatch: FlagsMatchGetUserAllStaredRepos? = FlagsMatchGetUserAllStaredRepos.intersection, @Query("status") status: StatusGetUserAllStaredRepos? = null, @Query("desc") desc: kotlin.Boolean? = true, @Query("order_by") orderBy: OrderByGetUserAllStaredRepos? = OrderByGetUserAllStaredRepos.last_updated_at): kotlin.collections.List<DtoRepos4User>


    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetUserStaredRepos(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }


    /**
    * enum for parameter flagsMatch
    */
    @Serializable
    enum class FlagsMatchGetUserStaredRepos(val value: kotlin.String) {
        @SerialName(value = "intersection") intersection("intersection"),
        @SerialName(value = "union") union("union")
    }


    /**
    * enum for parameter status
    */
    @Serializable
    enum class StatusGetUserStaredRepos(val value: kotlin.String) {
        @SerialName(value = "active") active("active"),
        @SerialName(value = "archived") archived("archived")
    }


    /**
    * enum for parameter orderBy
    */
    @Serializable
    enum class OrderByGetUserStaredRepos(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "last_updated_at") last_updated_at("last_updated_at"),
        @SerialName(value = "stars") stars("stars"),
        @SerialName(value = "forks") forks("forks")
    }

    /**
     * GET users/{username}/stared-repos
     * 获取用户 Star 仓库。Get user starred repositories.
     * 分页查询指定用户 Star 的仓库列表，支持搜索和状态筛选。 Paginate the repositories starred by the specified user. Supports search and status filtering. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @param search 过滤仓库。Filter by repositories (optional)
     * @param flags 仓库类型标记，逗号分隔。Repository type flags, comma separated (optional)
     * @param flagsMatch flags 多值匹配模式。Flags match mode when multiple flags provided (optional, default to FlagsMatch.intersection)
     * @param status 仓库状态。Repository status (optional)
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param desc 排序顺序。Ordering. (optional, default to true)
     * @param orderBy 排序字段。Order field. (optional, default to OrderBy.last_updated_at)
     * @return [kotlin.collections.List<DtoRepos4User>]
     */
    @GET("users/{username}/stared-repos")
    suspend fun getUserStaredRepos(@Path("username") username: kotlin.String, @Query("search") search: kotlin.String? = null, @Query("flags") flags: FlagsGetUserStaredRepos? = null, @Query("flags_match") flagsMatch: FlagsMatchGetUserStaredRepos? = FlagsMatchGetUserStaredRepos.intersection, @Query("status") status: StatusGetUserStaredRepos? = null, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("desc") desc: kotlin.Boolean? = true, @Query("order_by") orderBy: OrderByGetUserStaredRepos? = OrderByGetUserStaredRepos.last_updated_at): kotlin.collections.List<DtoRepos4User>


    /**
    * enum for parameter filterType
    */
    @Serializable
    enum class FilterTypeListStarUsers(val value: kotlin.String) {
        @SerialName(value = "all") all("all"),
        @SerialName(value = "followed") followed("followed")
    }

    /**
     * GET {slug}/-/stars
     * 获取仓库 Star 用户列表。Get repository star users.
     * 分页查询指定仓库/组织的 Star 用户，支持按「全部」或「我关注的」筛选。 Paginate the star users of a repository/group, supports filtering by \&quot;all\&quot; or \&quot;followed\&quot;. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param filterType 筛选类型。Filter type.
     * @param page 页码。Page. (optional, default to 1)
     * @param pageSize 页码。Page. (optional, default to 10)
     * @return [DtoRepoStarUsers]
     */
    @GET("{slug}/-/stars")
    suspend fun listStarUsers(@Path("slug") slug: kotlin.String, @Query("filter_type") filterType: FilterTypeListStarUsers, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): DtoRepoStarUsers

}
