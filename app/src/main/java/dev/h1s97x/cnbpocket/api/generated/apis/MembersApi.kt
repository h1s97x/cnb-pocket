package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoListInheritMembers
import dev.h1s97x.cnbpocket.api.generated.models.DtoMember4GetAllMembersByRoot
import dev.h1s97x.cnbpocket.api.generated.models.DtoMemberAccessLevel
import dev.h1s97x.cnbpocket.api.generated.models.DtoMemberAccessLevelInSlugUnion
import dev.h1s97x.cnbpocket.api.generated.models.DtoOutsideCollaboratorInRepo
import dev.h1s97x.cnbpocket.api.generated.models.DtoUpdateMembersRequest
import dev.h1s97x.cnbpocket.api.generated.models.DtoUsersWithAccessLevelInSlug

interface MembersApi {
    /**
     * POST {group}/-/members/{username}
     * 添加成员。Add members.
     * 向指定组织中添加新成员并分配权限角色。 Add a new member with a permission role to the specified organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @param request 成员信息。Member information.
     * @return [Unit]
     */
    @POST("{group}/-/members/{username}")
    suspend fun addMembersOfGroup(@Path("group") group: kotlin.String, @Path("username") username: kotlin.String, @Body request: DtoUpdateMembersRequest)

    /**
     * POST {mission}/-/members/{username}
     * 添加成员。Add members.
     * 向指定任务集中添加新成员并分配权限角色。 Add a new member with a permission role to the specified mission. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param mission 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @param request 成员信息。Member information.
     * @return [Unit]
     */
    @POST("{mission}/-/members/{username}")
    suspend fun addMembersOfMission(@Path("mission") mission: kotlin.String, @Path("username") username: kotlin.String, @Body request: DtoUpdateMembersRequest)

    /**
     * POST {registry}/-/members/{username}
     * 添加成员。Add members.
     * 向指定制品库中添加新成员并分配权限角色。 Add a new member with a permission role to the specified registry. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param registry 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @param request 成员信息。Member information.
     * @return [Unit]
     */
    @POST("{registry}/-/members/{username}")
    suspend fun addMembersOfRegistry(@Path("registry") registry: kotlin.String, @Path("username") username: kotlin.String, @Body request: DtoUpdateMembersRequest)

    /**
     * POST {repo}/-/members/{username}
     * 添加成员。Add members.
     * 向指定仓库中添加新成员并分配权限角色。 Add a new member with a permission role to the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @param request 成员信息。Member information.
     * @return [Unit]
     */
    @POST("{repo}/-/members/{username}")
    suspend fun addMembersOfRepo(@Path("repo", encoded = true) repo: kotlin.String, @Path("username") username: kotlin.String, @Body request: DtoUpdateMembersRequest)

    /**
     * DELETE {group}/-/members/{username}
     * 移除组织直接成员。Remove organization direct member.
     * 从指定组织中移除一个直属成员。 Remove a direct member from the specified organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @return [Unit]
     */
    @DELETE("{group}/-/members/{username}")
    suspend fun deleteMembersOfGroup(@Path("group") group: kotlin.String, @Path("username") username: kotlin.String)

    /**
     * DELETE {repo}/-/members/{username}
     * 删除仓库成员。Remove repo member.
     * 从指定仓库中移除一个直属成员。 Remove a direct member from the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @return [Unit]
     */
    @DELETE("{repo}/-/members/{username}")
    suspend fun deleteMembersOfRepo(@Path("repo", encoded = true) repo: kotlin.String, @Path("username") username: kotlin.String)

    /**
     * DELETE {slug}/-/outside-collaborators/{username}
     * 删除外部贡献者。Remove external contributors.
     * 从指定仓库中移除一个外部贡献者。 Remove an external contributor from the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @return [Unit]
     */
    @DELETE("{slug}/-/outside-collaborators/{username}")
    suspend fun deleteOutsideCollaborators(@Path("slug") slug: kotlin.String, @Path("username") username: kotlin.String)

    /**
     * GET {group}/-/members/access-level
     * 获取访问成员权限。Get access member permissions.
     * 获取当前层级成员的访问权限信息。 Get permission information for accessing members at current level. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param includeInherit 是否包含继承的权限。If inherited permissions are included. (optional, default to true)
     * @return [DtoMemberAccessLevelInSlugUnion]
     */
    @GET("{group}/-/members/access-level")
    suspend fun getMemberAccessLevelOfGroup(@Path("group") group: kotlin.String, @Query("include_inherit") includeInherit: kotlin.Boolean? = true): DtoMemberAccessLevelInSlugUnion

    /**
     * GET {mission}/-/members/access-level
     * 获取任务集访问成员权限。Get mission access member permissions.
     * 获取当前层级成员的访问权限信息。 Get permission information for accessing members at current level. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param mission 资源路径。Resource slug.
     * @param includeInherit 是否包含继承的权限。If inherited permissions are included. (optional, default to true)
     * @return [DtoMemberAccessLevelInSlugUnion]
     */
    @GET("{mission}/-/members/access-level")
    suspend fun getMemberAccessLevelOfMission(@Path("mission") mission: kotlin.String, @Query("include_inherit") includeInherit: kotlin.Boolean? = true): DtoMemberAccessLevelInSlugUnion

    /**
     * GET {registry}/-/members/access-level
     * 获取制品库访问成员权限。Get registry access member permissions.
     * 获取当前层级成员的访问权限信息。 Get permission information for accessing members at current level. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param registry 资源路径。Resource slug.
     * @param includeInherit 是否包含继承的权限。If inherited permissions are included. (optional, default to true)
     * @return [DtoMemberAccessLevelInSlugUnion]
     */
    @GET("{registry}/-/members/access-level")
    suspend fun getMemberAccessLevelOfRegistry(@Path("registry") registry: kotlin.String, @Query("include_inherit") includeInherit: kotlin.Boolean? = true): DtoMemberAccessLevelInSlugUnion

    /**
     * GET {repo}/-/members/access-level
     * 获取成员访问权限。Get member access level.
     * 获取当前层级成员的访问权限信息。 Get permission information for accessing members at current level. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 资源路径。Resource slug.
     * @param includeInherit 是否包含继承的权限。If inherited permissions are included. (optional, default to true)
     * @return [DtoMemberAccessLevelInSlugUnion]
     */
    @GET("{repo}/-/members/access-level")
    suspend fun getMemberAccessLevelOfRepo(@Path("repo", encoded = true) repo: kotlin.String, @Query("include_inherit") includeInherit: kotlin.Boolean? = true): DtoMemberAccessLevelInSlugUnion


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListAllMembers(val value: kotlin.String) {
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
    enum class OrderByListAllMembers(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "stars") stars("stars"),
        @SerialName(value = "follower") follower("follower")
    }

    /**
     * GET {slug}/-/list-members
     * 获取仓库有效成员列表。List repository active members.
     * 获取仓库所有有效成员（含直接成员和通过组织继承的成员）。 Get all active members of the repository, including direct members and those inherited from the parent organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param role 角色。Role. (optional)
     * @param search 过滤成员。Filter by member (optional)
     * @param names 精准匹配用户名,多个用户名用逗号间隔。Exact username matching, multiple usernames separated by commas. (optional)
     * @param orderBy 排序字段。Order field. (optional, default to OrderBy.created_at)
     * @param desc 排序顺序。Ordering. (optional, default to false)
     * @return [kotlin.collections.List<DtoUsersWithAccessLevelInSlug>]
     */
    @GET("{slug}/-/list-members")
    suspend fun listAllMembers(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("role") role: RoleListAllMembers? = null, @Query("search") search: kotlin.String? = null, @Query("names") names: kotlin.String? = null, @Query("order_by") orderBy: OrderByListAllMembers? = OrderByListAllMembers.created_at, @Query("desc") desc: kotlin.Boolean? = false): kotlin.collections.List<DtoUsersWithAccessLevelInSlug>


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListAllMembersByRoot(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master"),
        @SerialName(value = "Owner") Owner("Owner")
    }

    /**
     * GET {slug}/-/all-members
     * 获取所有成员。Get all members.
     * 查询根组织下所有有效成员，包含用户名、权限角色、加入时间等详细信息。 Query all active members under the root organization, including username, role, join time, and other details. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param page 第几页，从1开始。Page number, starting from 1. (optional, default to 1)
     * @param pageSize 每页多少条数据。Number of items per page. (optional, default to 10)
     * @param role 筛选角色。Filter by role. (optional)
     * @param search 过滤成员。Filter members. (optional)
     * @return [kotlin.collections.List<DtoMember4GetAllMembersByRoot>]
     */
    @GET("{slug}/-/all-members")
    suspend fun listAllMembersByRoot(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("role") role: RoleListAllMembersByRoot? = null, @Query("search") search: kotlin.String? = null): kotlin.collections.List<DtoMember4GetAllMembersByRoot>


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListAllOutsideCollaboratorsByRoot(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer")
    }

    /**
     * GET {slug}/-/all-outside-collaborators
     * 获取外部贡献者列表。Get external contributors.
     * 查询根组织下所有外部贡献者，包含用户名、权限角色、加入时间等信息。 Query all external contributors under the root organization, including username, role, join time, etc. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param page 第几页，从1开始。Page number, starting from 1. (optional, default to 1)
     * @param pageSize 每页多少条数据。Number of items per page. (optional, default to 10)
     * @param role 筛选角色。Filter by role. (optional)
     * @param search 过滤成员。Filter members. (optional)
     * @return [kotlin.collections.List<DtoMember4GetAllMembersByRoot>]
     */
    @GET("{slug}/-/all-outside-collaborators")
    suspend fun listAllOutsideCollaboratorsByRoot(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("role") role: RoleListAllOutsideCollaboratorsByRoot? = null, @Query("search") search: kotlin.String? = null): kotlin.collections.List<DtoMember4GetAllMembersByRoot>


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListInheritMembersOfGroup(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master"),
        @SerialName(value = "Owner") Owner("Owner")
    }

    /**
     * GET {group}/-/inherit-members
     * 获取继承成员。List inherited members.
     * 获取从父组织继承而来的成员列表。 List members inherited from parent organizations. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param search 过滤成员。Filter by member (optional)
     * @param role 角色。Role. (optional)
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @return [kotlin.collections.List<DtoListInheritMembers>]
     */
    @GET("{group}/-/inherit-members")
    suspend fun listInheritMembersOfGroup(@Path("group") group: kotlin.String, @Query("search") search: kotlin.String? = null, @Query("role") role: RoleListInheritMembersOfGroup? = null, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<DtoListInheritMembers>


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListInheritMembersOfRepo(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master"),
        @SerialName(value = "Owner") Owner("Owner")
    }

    /**
     * GET {repo}/-/inherit-members
     * 获取继承成员。List inherited members.
     * 获取从父组织继承而来的成员列表。 List members inherited from parent organizations. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 资源路径。Resource slug.
     * @param search 过滤成员。Filter by member (optional)
     * @param role 角色。Role. (optional)
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @return [kotlin.collections.List<DtoListInheritMembers>]
     */
    @GET("{repo}/-/inherit-members")
    suspend fun listInheritMembersOfRepo(@Path("repo", encoded = true) repo: kotlin.String, @Query("search") search: kotlin.String? = null, @Query("role") role: RoleListInheritMembersOfRepo? = null, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<DtoListInheritMembers>

    /**
     * GET {group}/-/members/{username}/access-level
     * 获取成员权限。Get member permissions.
     * 结果按组织层级来展示, 包含上层组织的权限继承信息。 Get specified member&#39;s permissions with organizational hierarchy, including inherited permissions from parent organizations. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @return [kotlin.collections.List<DtoMemberAccessLevel>]
     */
    @GET("{group}/-/members/{username}/access-level")
    suspend fun listMemberAccessLevelOfGroup(@Path("group") group: kotlin.String, @Path("username") username: kotlin.String): kotlin.collections.List<DtoMemberAccessLevel>

    /**
     * GET {mission}/-/members/{username}/access-level
     * 获取任务集成员权限。Get mission member permission.
     * 结果按组织层级来展示, 包含上层组织的权限继承信息。 Get specified member&#39;s permissions with organizational hierarchy, including inherited permissions from parent organizations. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  mission-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param mission 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @return [kotlin.collections.List<DtoMemberAccessLevel>]
     */
    @GET("{mission}/-/members/{username}/access-level")
    suspend fun listMemberAccessLevelOfMission(@Path("mission") mission: kotlin.String, @Path("username") username: kotlin.String): kotlin.collections.List<DtoMemberAccessLevel>

    /**
     * GET {registry}/-/members/{username}/access-level
     * 获取制品库成员权限。Get registry member permission.
     * 结果按组织层级来展示, 包含上层组织的权限继承信息。 Get specified member&#39;s permissions with organizational hierarchy, including inherited permissions from parent organizations. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  registry-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param registry 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @return [kotlin.collections.List<DtoMemberAccessLevel>]
     */
    @GET("{registry}/-/members/{username}/access-level")
    suspend fun listMemberAccessLevelOfRegistry(@Path("registry") registry: kotlin.String, @Path("username") username: kotlin.String): kotlin.collections.List<DtoMemberAccessLevel>

    /**
     * GET {repo}/-/members/{username}/access-level
     * 获取仓库成员权限。Get repository member permission.
     * 结果按组织层级来展示, 包含上层组织的权限继承信息。 Get specified member&#39;s permissions with organizational hierarchy, including inherited permissions from parent organizations. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @return [kotlin.collections.List<DtoMemberAccessLevel>]
     */
    @GET("{repo}/-/members/{username}/access-level")
    suspend fun listMemberAccessLevelOfRepo(@Path("repo", encoded = true) repo: kotlin.String, @Path("username") username: kotlin.String): kotlin.collections.List<DtoMemberAccessLevel>


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListMembersOfGroup(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master"),
        @SerialName(value = "Owner") Owner("Owner")
    }

    /**
     * GET {group}/-/members
     * 获取组织直接成员列表。List organization direct members.
     * 获取组织中不包含继承关系的直属成员列表。 List direct members of an organization, excluding inherited members. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param role 角色。Role. (optional)
     * @param search 过滤成员。Filter by member. (optional)
     * @return [kotlin.collections.List<DtoUsersWithAccessLevelInSlug>]
     */
    @GET("{group}/-/members")
    suspend fun listMembersOfGroup(@Path("group") group: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("role") role: RoleListMembersOfGroup? = null, @Query("search") search: kotlin.String? = null): kotlin.collections.List<DtoUsersWithAccessLevelInSlug>


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListMembersOfRepo(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master"),
        @SerialName(value = "Owner") Owner("Owner")
    }

    /**
     * GET {repo}/-/members
     * 获取仓库直接成员列表。List repository direct members.
     * 获取仓库中不包含继承关系的直属成员列表。 List direct members of a repository, excluding inherited members. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 资源路径。Resource slug.
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param role 角色。Role. (optional)
     * @param search 过滤成员。Filter by member. (optional)
     * @return [kotlin.collections.List<DtoUsersWithAccessLevelInSlug>]
     */
    @GET("{repo}/-/members")
    suspend fun listMembersOfRepo(@Path("repo", encoded = true) repo: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("role") role: RoleListMembersOfRepo? = null, @Query("search") search: kotlin.String? = null): kotlin.collections.List<DtoUsersWithAccessLevelInSlug>


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListOutsideCollaborators(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master")
    }

    /**
     * GET {slug}/-/outside-collaborators
     * 获取外部贡献者。List external contributors.
     * 查询指定仓库的外部贡献者列表，外部贡献者不属于成员但拥有特定权限。 Query external contributors of the specified repository. External contributors have specific permissions without being members. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param role 角色。Role. (optional)
     * @param search 过滤成员。Filter by member. (optional)
     * @return [kotlin.collections.List<DtoOutsideCollaboratorInRepo>]
     */
    @GET("{slug}/-/outside-collaborators")
    suspend fun listOutsideCollaborators(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("role") role: RoleListOutsideCollaborators? = null, @Query("search") search: kotlin.String? = null): kotlin.collections.List<DtoOutsideCollaboratorInRepo>

    /**
     * PUT {group}/-/members/{username}
     * 更新组织成员权限。Update member permission.
     * 更新指定组织中直属成员的权限信息。 Update permission information for direct members in specified organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @param request 成员信息。Member information.
     * @return [Unit]
     */
    @PUT("{group}/-/members/{username}")
    suspend fun updateMembersOfGroup(@Path("group") group: kotlin.String, @Path("username") username: kotlin.String, @Body request: DtoUpdateMembersRequest)

    /**
     * PUT {repo}/-/members/{username}
     * 更新仓库成员权限。Update repository member permission.
     * 更新指定仓库中直属成员的权限信息。 Update permission information for direct members in specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param repo 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @param request 成员信息。Member information.
     * @return [Unit]
     */
    @PUT("{repo}/-/members/{username}")
    suspend fun updateMembersOfRepo(@Path("repo", encoded = true) repo: kotlin.String, @Path("username") username: kotlin.String, @Body request: DtoUpdateMembersRequest)


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleUpdateOutsideCollaborators(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer")
    }

    /**
     * PUT {slug}/-/outside-collaborators/{username}
     * 更新外部贡献者权限。Update contributor permission.
     * 修改指定仓库中外部贡献者的权限角色。 Modify the permission role of an external contributor in the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param username 用户名。Username.
     * @param role 角色。Role.
     * @return [Unit]
     */
    @PUT("{slug}/-/outside-collaborators/{username}")
    suspend fun updateOutsideCollaborators(@Path("slug") slug: kotlin.String, @Path("username") username: kotlin.String, @Query("role") role: RoleUpdateOutsideCollaborators)

}
