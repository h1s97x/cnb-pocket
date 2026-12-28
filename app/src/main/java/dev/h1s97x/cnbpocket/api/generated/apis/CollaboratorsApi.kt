package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoMember4GetAllMembersByRoot
import dev.h1s97x.cnbpocket.api.generated.models.DtoOutsideCollaboratorInRepo

interface CollaboratorsApi {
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
