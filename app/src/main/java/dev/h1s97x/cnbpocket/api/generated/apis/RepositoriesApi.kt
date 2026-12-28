package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoCreateRepoReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoListForks
import dev.h1s97x.cnbpocket.api.generated.models.DtoRepoPatch
import dev.h1s97x.cnbpocket.api.generated.models.DtoRepos4User
import dev.h1s97x.cnbpocket.api.generated.models.DtoRepos4UserBase
import dev.h1s97x.cnbpocket.api.generated.models.DtoRepos4UserWithCount
import dev.h1s97x.cnbpocket.api.generated.models.DtoTransferSlugReq

interface RepositoriesApi {
    /**
     * POST {slug}/-/settings/archive
     * 归档仓库。Archive repository.
     * 将仓库归档，使其变为只读状态。 Archive the repository, making it read-only. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw,repo-code:rw
     * Responses:
     *  - 200: OK
     *
     * @param slug 仓库路径。Repo path.
     * @return [Unit]
     */
    @POST("{slug}/-/settings/archive")
    suspend fun archiveRepo(@Path("slug") slug: kotlin.String)

    /**
     * POST {slug}/-/repos
     * 创建仓库。Create repositories.
     * 在指定组织下创建一个新仓库。 Create a new repository under the specified organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:rw
     * Responses:
     *  - 201: Created
     *
     * @param slug 组织路径。Group slug.
     * @param request 仓库信息。Repo information.
     * @return [Unit]
     */
    @POST("{slug}/-/repos")
    suspend fun createRepo(@Path("slug") slug: kotlin.String, @Body request: DtoCreateRepoReq)

    /**
     * DELETE {repo}
     * 删除指定仓库。Delete the specified repository.
     * 删除指定的仓库及其所有数据。 Delete the specified repository and all its data. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-delete:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param xCnbIdentityTicket 微信身份验证票据，首次请求不传会返回新票据。WeChat auth ticket, will return new ticket if not provided in first request. (optional)
     * @return [Unit]
     */
    @DELETE("{repo}")
    suspend fun deleteRepo(@Path("repo", encoded = true) repo: kotlin.String, @Header("x-cnb-identity-ticket") xCnbIdentityTicket: kotlin.String? = null)

    /**
     * GET {repo}
     * 获取仓库信息。Get repository info.
     * 获取指定仓库的详细信息。 Get the detailed information of the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: 仓库。Repository.
     *
     * @param repo 仓库路径。Repo path.
     * @return [DtoRepos4User]
     */
    @GET("{repo}")
    suspend fun getByID(@Path("repo", encoded = true) repo: kotlin.String): DtoRepos4User


    /**
    * enum for parameter filterType
    */
    @Serializable
    enum class FilterTypeGetGroupSubRepos(val value: kotlin.String) {
        @SerialName(value = "private") `private`("private"),
        @SerialName(value = "public") `public`("public"),
        @SerialName(value = "secret") secret("secret")
    }


    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetGroupSubRepos(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }


    /**
    * enum for parameter flagsMatch
    */
    @Serializable
    enum class FlagsMatchGetGroupSubRepos(val value: kotlin.String) {
        @SerialName(value = "intersection") intersection("intersection"),
        @SerialName(value = "union") union("union")
    }


    /**
    * enum for parameter status
    */
    @Serializable
    enum class StatusGetGroupSubRepos(val value: kotlin.String) {
        @SerialName(value = "active") active("active"),
        @SerialName(value = "archived") archived("archived")
    }


    /**
    * enum for parameter orderBy
    */
    @Serializable
    enum class OrderByGetGroupSubRepos(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "last_updated_at") last_updated_at("last_updated_at"),
        @SerialName(value = "stars") stars("stars"),
        @SerialName(value = "slug_path") slug_path("slug_path"),
        @SerialName(value = "forks") forks("forks")
    }


    /**
    * enum for parameter descendant
    */
    @Serializable
    enum class DescendantGetGroupSubRepos(val value: kotlin.String) {
        @SerialName(value = "all") all("all"),
        @SerialName(value = "sub") sub("sub"),
        @SerialName(value = "grand") grand("grand")
    }

    /**
     * GET {slug}/-/repos
     * 查询组织可见仓库。List visible repos.
     * 分页查询组织下用户有权限查看的仓库列表，支持按类型、状态等条件过滤。 Paginate repositories that the user has access to within the organization. Supports filtering by type, status, etc. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param page 分页页码。Pagination page number. (optional, default to 1L)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10L)
     * @param filterType 仓库类型。Repositories type. (optional)
     * @param flags 仓库类型标记，逗号分隔。Repository type flags, comma separated (optional)
     * @param flagsMatch flags 多值匹配模式。Flags match mode when multiple flags provided (optional, default to FlagsMatch.intersection)
     * @param status 仓库状态。Repository status (optional)
     * @param orderBy 排序字段。Order field (optional, default to OrderBy.last_updated_at)
     * @param desc 排序顺序。Ordering. (optional, default to true)
     * @param descendant 查全部/查询直接属于当前组织的仓库/查询子组织的仓库。Get all/Get repos belong to current org or sub-organization (optional)
     * @param search 关键字。Key word. (optional)
     * @return [kotlin.collections.List<DtoRepos4User>]
     */
    @GET("{slug}/-/repos")
    suspend fun getGroupSubRepos(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Long? = 1L, @Query("page_size") pageSize: kotlin.Long? = 10L, @Query("filter_type") filterType: FilterTypeGetGroupSubRepos? = null, @Query("flags") flags: FlagsGetGroupSubRepos? = null, @Query("flags_match") flagsMatch: FlagsMatchGetGroupSubRepos? = FlagsMatchGetGroupSubRepos.intersection, @Query("status") status: StatusGetGroupSubRepos? = null, @Query("order_by") orderBy: OrderByGetGroupSubRepos? = OrderByGetGroupSubRepos.last_updated_at, @Query("desc") desc: kotlin.Boolean? = true, @Query("descendant") descendant: DescendantGetGroupSubRepos? = null, @Query("search") search: kotlin.String? = null): kotlin.collections.List<DtoRepos4User>

    /**
     * GET {slug}/-/pinned-repos
     * 获取仓库墙列表。Get pinned repositories.
     * 获取指定组织的仓库墙列表。 Get the list of pinned repositories for the specified organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @return [kotlin.collections.List<DtoRepos4UserBase>]
     */
    @GET("{slug}/-/pinned-repos")
    suspend fun getPinnedRepoByGroup(@Path("slug") slug: kotlin.String): kotlin.collections.List<DtoRepos4UserBase>

    /**
     * GET users/{username}/pinned-repos
     * 获取用户仓库墙。Get user pinned repositories.
     * 获取指定用户仓库墙中的仓库列表。 Get the pinned repositories of the specified user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @return [kotlin.collections.List<DtoRepos4User>]
     */
    @GET("users/{username}/pinned-repos")
    suspend fun getPinnedRepoByID(@Path("username") username: kotlin.String): kotlin.collections.List<DtoRepos4User>


    /**
    * enum for parameter filterType
    */
    @Serializable
    enum class FilterTypeGetRepos(val value: kotlin.String) {
        @SerialName(value = "private") `private`("private"),
        @SerialName(value = "public") `public`("public"),
        @SerialName(value = "secret") secret("secret")
    }


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleGetRepos(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master"),
        @SerialName(value = "Owner") Owner("Owner")
    }


    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetRepos(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }


    /**
    * enum for parameter flagsMatch
    */
    @Serializable
    enum class FlagsMatchGetRepos(val value: kotlin.String) {
        @SerialName(value = "intersection") intersection("intersection"),
        @SerialName(value = "union") union("union")
    }


    /**
    * enum for parameter status
    */
    @Serializable
    enum class StatusGetRepos(val value: kotlin.String) {
        @SerialName(value = "active") active("active"),
        @SerialName(value = "archived") archived("archived")
    }


    /**
    * enum for parameter orderBy
    */
    @Serializable
    enum class OrderByGetRepos(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "last_updated_at") last_updated_at("last_updated_at"),
        @SerialName(value = "stars") stars("stars"),
        @SerialName(value = "slug_path") slug_path("slug_path"),
        @SerialName(value = "forks") forks("forks")
    }

    /**
     * GET user/repos
     * 获取我的仓库。List my repositories.
     * 获取当前用户拥有指定权限及其以上权限的仓库。 List repositories owned by the current user with the specified permissions or higher. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param search 按仓库筛选。Filter by repositories. (optional)
     * @param filterType 仓库类型。Repository type. (optional)
     * @param role 最小仓库权限，默认owner。Minima repository permissions (optional, default to Role.Owner)
     * @param flags 仓库类型标记，逗号分隔。Repository type flags, comma separated (optional)
     * @param flagsMatch flags 多值匹配模式。Flags match mode when multiple flags provided (optional, default to FlagsMatch.intersection)
     * @param status 仓库状态。Repository status (optional)
     * @param orderBy 排序字段。Order field. (optional, default to OrderBy.last_updated_at)
     * @param desc 排序顺序。Ordering. (optional, default to true)
     * @return [kotlin.collections.List<DtoRepos4UserWithCount>]
     */
    @GET("user/repos")
    suspend fun getRepos(@Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("search") search: kotlin.String? = null, @Query("filter_type") filterType: FilterTypeGetRepos? = null, @Query("role") role: RoleGetRepos? = RoleGetRepos.Owner, @Query("flags") flags: FlagsGetRepos? = null, @Query("flags_match") flagsMatch: FlagsMatchGetRepos? = FlagsMatchGetRepos.intersection, @Query("status") status: StatusGetRepos? = null, @Query("order_by") orderBy: OrderByGetRepos? = OrderByGetRepos.last_updated_at, @Query("desc") desc: kotlin.Boolean? = true): kotlin.collections.List<DtoRepos4UserWithCount>


    /**
    * enum for parameter filterType
    */
    @Serializable
    enum class FilterTypeGetReposByUserName(val value: kotlin.String) {
        @SerialName(value = "private") `private`("private"),
        @SerialName(value = "public") `public`("public"),
        @SerialName(value = "secret") secret("secret")
    }


    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetReposByUserName(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }


    /**
    * enum for parameter flagsMatch
    */
    @Serializable
    enum class FlagsMatchGetReposByUserName(val value: kotlin.String) {
        @SerialName(value = "intersection") intersection("intersection"),
        @SerialName(value = "union") union("union")
    }


    /**
    * enum for parameter status
    */
    @Serializable
    enum class StatusGetReposByUserName(val value: kotlin.String) {
        @SerialName(value = "active") active("active"),
        @SerialName(value = "archived") archived("archived")
    }


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleGetReposByUserName(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master"),
        @SerialName(value = "Owner") Owner("Owner")
    }


    /**
    * enum for parameter orderBy
    */
    @Serializable
    enum class OrderByGetReposByUserName(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "last_updated_at") last_updated_at("last_updated_at"),
        @SerialName(value = "stars") stars("stars"),
        @SerialName(value = "slug_path") slug_path("slug_path"),
        @SerialName(value = "forks") forks("forks")
    }

    /**
     * GET users/{username}/repos
     * 获取用户可见仓库。List user visible repositories.
     * 获取指定用户有指定以上权限并且客人态可见的仓库。 List repositories where the specified user has the specified permission level or higher and are visible to guests. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @param search 按仓库筛选。Filter by repositories. (optional)
     * @param filterType 仓库类型。Repositories type. (optional)
     * @param flags 仓库类型标记，逗号分隔。Repository type flags, comma separated (optional)
     * @param flagsMatch flags 多值匹配模式。Flags match mode when multiple flags provided (optional, default to FlagsMatch.intersection)
     * @param status 仓库状态。Repository status (optional)
     * @param role 最小仓库权限，默认owner。Minima repository permissions. (optional, default to Role.Owner)
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param desc 排序顺序。Ordering. (optional, default to true)
     * @param orderBy 排序字段。Order field. (optional, default to OrderBy.last_updated_at)
     * @return [kotlin.collections.List<DtoRepos4User>]
     */
    @GET("users/{username}/repos")
    suspend fun getReposByUserName(@Path("username") username: kotlin.String, @Query("search") search: kotlin.String? = null, @Query("filter_type") filterType: FilterTypeGetReposByUserName? = null, @Query("flags") flags: FlagsGetReposByUserName? = null, @Query("flags_match") flagsMatch: FlagsMatchGetReposByUserName? = FlagsMatchGetReposByUserName.intersection, @Query("status") status: StatusGetReposByUserName? = null, @Query("role") role: RoleGetReposByUserName? = RoleGetReposByUserName.Owner, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("desc") desc: kotlin.Boolean? = true, @Query("order_by") orderBy: OrderByGetReposByUserName? = OrderByGetReposByUserName.last_updated_at): kotlin.collections.List<DtoRepos4User>

    /**
     * GET {repo}/-/forks
     * 获取仓库 Fork 列表。Get repository fork list.
     * 获取指定仓库的 fork 列表。 Get the fork list of the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repository path.
     * @param startFromRoot 是否从fork根节点开始展示。Whether to start from the root node of the fork. (optional, default to false)
     * @param page 页码。Pagination page number. (optional, default to 1)
     * @param pageSize 每页大小。Pagination page size. (optional, default to 10)
     * @return [DtoListForks]
     */
    @GET("{repo}/-/forks")
    suspend fun listForksRepos(@Path("repo", encoded = true) repo: kotlin.String, @Query("start_from_root") startFromRoot: kotlin.Boolean? = false, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): DtoListForks

    /**
     * PUT {slug}/-/pinned-repos
     * 更新组织仓库墙。Update pinned repos.
     * 全量更新指定组织的仓库墙配置。 Fully replace the organization&#39;s pinned repository list. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param request 仓库路径。Repo path.
     * @return [kotlin.collections.List<DtoRepos4UserBase>]
     */
    @PUT("{slug}/-/pinned-repos")
    suspend fun setPinnedRepoByGroup(@Path("slug") slug: kotlin.String, @Body request: kotlin.collections.List<kotlin.String>): kotlin.collections.List<DtoRepos4UserBase>

    /**
     * POST {repo}/-/transfer
     * 转移仓库。Transfer a repository.
     * 将仓库转移到其他组织。 Transfer the repository to another organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw,repo-code:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 资源路径。Resource slug.
     * @param request 请求参数。Request body.
     * @return [Unit]
     */
    @POST("{repo}/-/transfer")
    suspend fun transferRepo(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoTransferSlugReq)

    /**
     * POST {slug}/-/settings/unarchive
     * 解除归档。Unarchive repository.
     * 从归档状态中恢复仓库。 Restore a repository from archived status. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw,repo-code:rw
     * Responses:
     *  - 200: OK
     *
     * @param slug 仓库路径。Repo path.
     * @return [Unit]
     */
    @POST("{slug}/-/settings/unarchive")
    suspend fun unArchiveRepo(@Path("slug") slug: kotlin.String)

    /**
     * PATCH {repo}
     * 更新仓库信息。Update repository information.
     * 可更新的内容为：仓库简介、仓库站点、仓库主题、开源许可证。 Updatable fields: repository description, site, topic, and open source license. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库路径。Repo path.
     * @param request 请求体。Request body.
     * @return [Unit]
     */
    @PATCH("{repo}")
    suspend fun updateRepo(@Path("repo", encoded = true) repo: kotlin.String, @Body request: DtoRepoPatch)

}
