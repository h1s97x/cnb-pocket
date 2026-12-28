package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiBranchProtection
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoCreateGroupReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoGroupSettingReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoOrganizationAccess
import dev.h1s97x.cnbpocket.api.generated.models.DtoOrganizationSettingWithParent
import dev.h1s97x.cnbpocket.api.generated.models.DtoOrganizationUnion
import dev.h1s97x.cnbpocket.api.generated.models.DtoTransferSlugReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoUpdateGroupReq
import dev.h1s97x.cnbpocket.api.generated.models.DtoUploadAssetsResponse
import dev.h1s97x.cnbpocket.api.generated.models.DtoUploadRequestParams

interface OrganizationsApi {
    /**
     * POST groups
     * 创建组织。Create organization.
     * 创建一个新的组织。 Create a new organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 201: Created
     *
     * @param request 组织信息。Group information.
     * @return [Unit]
     */
    @POST("groups")
    suspend fun createOrganization(@Body request: DtoCreateGroupReq)

    /**
     * DELETE {group}/-/git-group-settings/branch-protections/{id}
     * 删除根组织保护分支规则。Delete group branch protection rule.
     * 根据规则 ID 删除根组织下的一条保护分支规则。 Delete a branch protection rule under the root organization by rule ID. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 500: Internal Server Error
     *
     * @param group 组织名称。仅允许在根组织节点操作。Group name. Only allowed at the root organization node.
     * @param id 保护分支规则唯一标识符。Branch protection rule unique identifier.
     * @return [Unit]
     */
    @DELETE("{group}/-/git-group-settings/branch-protections/{id}")
    suspend fun deleteGroupBranchProtection(@Path("group") group: kotlin.String, @Path("id") id: kotlin.String)

    /**
     * DELETE {group}
     * 删除组织。Delete organization.
     * 删除指定组织，组织下存在子资源时禁止删除。 Delete the specified organization. Cannot be deleted if it contains sub-resources. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-delete:rw
     * Responses:
     *  - 200: OK
     *
     * @param group 组织路径。Group path.
     * @param xCnbIdentityTicket 微信身份验证票据，首次请求不传会返回新票据。WeChat auth ticket, will return new ticket if not provided in first request. (optional)
     * @return [Unit]
     */
    @DELETE("{group}")
    suspend fun deleteOrganization(@Path("group") group: kotlin.String, @Header("x-cnb-identity-ticket") xCnbIdentityTicket: kotlin.String? = null)

    /**
     * GET {group}
     * 获取组织信息。Get organization info.
     * 获取指定组织的详细信息，包括名称、描述、Logo 等。 Get detailed information of the specified organization, including name, description, logo, etc. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: 组织。Organization.
     *
     * @param group 组织路径。Group path.
     * @return [DtoOrganizationAccess]
     */
    @GET("{group}")
    suspend fun getGroup(@Path("group") group: kotlin.String): DtoOrganizationAccess

    /**
     * GET {group}/-/git-group-settings/branch-protections/{id}
     * 获取根组织保护分支规则。Get group branch protection rule.
     * 根据规则 ID 获取根组织保护分支规则的详细配置，包括匹配模式、合并要求、推送管控等。 Get detailed configuration of a specific branch protection rule under the root organization by rule ID. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param group 组织名称。仅允许在根组织节点操作。Group name. Only allowed at the root organization node.
     * @param id 保护分支规则唯一标识符。Branch protection rule unique identifier.
     * @return [ApiBranchProtection]
     */
    @GET("{group}/-/git-group-settings/branch-protections/{id}")
    suspend fun getGroupBranchProtection(@Path("group") group: kotlin.String, @Path("id") id: kotlin.String): ApiBranchProtection

    /**
     * GET {slug}/-/settings
     * 获取组织配置。Get organization settings.
     * 获取组织的安全设置，包括成员可见性、子组织可见性、水印设置等。 Get organization security settings, including member visibility, sub-organization visibility, watermark settings, etc. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 组织路径。Group path.
     * @return [DtoOrganizationSettingWithParent]
     */
    @GET("{slug}/-/settings")
    suspend fun getGroupSetting(@Path("slug") slug: kotlin.String): DtoOrganizationSettingWithParent

    /**
     * GET users/{username}/groups
     * 获取用户顶层组织。Get user top-level organizations.
     * 获取指定用户拥有权限的顶层组织列表。 Get a list of top-level organizations that the specified user has permissions to access. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @param search 按组织筛选。Filter organizations. (optional)
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @return [DtoOrganizationUnion]
     */
    @GET("users/{username}/groups")
    suspend fun getGroupsByUserID(@Path("username") username: kotlin.String, @Query("search") search: kotlin.String? = null, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): DtoOrganizationUnion

    /**
     * GET {group}/-/git-group-settings/branch-protections
     * 查询根组织保护分支规则列表。List group branch protection rules.
     * 查询根组织中配置的所有保护分支规则列表。返回每条规则的匹配模式、合并要求、推送管控等信息。 List all configured branch protection rules under the root organization. Returns the match pattern, merge requirements, push restrictions, etc. for each rule. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:r
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param group 组织名称。仅允许在根组织节点操作。Group name. Only allowed at the root organization node.
     * @return [kotlin.collections.List<ApiBranchProtection>]
     */
    @GET("{group}/-/git-group-settings/branch-protections")
    suspend fun listGroupBranchProtections(@Path("group") group: kotlin.String): kotlin.collections.List<ApiBranchProtection>

    /**
     * GET user/groups/{slug}
     * 查询子组织列表。Get sub-organizations.
     * 查询当前用户在指定组织下拥有指定权限的子组织列表。 List sub-organizations under the specified organization where the current user has the specified permission. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 组织路径。Group slug.
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param access 访问权限级别。Access level. (optional)
     * @return [kotlin.collections.List<DtoOrganizationAccess>]
     */
    @GET("user/groups/{slug}")
    suspend fun listGroups(@Path("slug") slug: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("access") access: kotlin.Int? = null): kotlin.collections.List<DtoOrganizationAccess>

    /**
     * GET {slug}/-/sub-groups
     * 获取子组织列表。Get sub-organizations.
     * 获取指定组织下的子组织列表。 Get the list of sub-organizations under the specified organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-resource:r
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param search 按组织筛选。Filter organization. (optional)
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @return [kotlin.collections.List<DtoOrganizationUnion>]
     */
    @GET("{slug}/-/sub-groups")
    suspend fun listSubgroups(@Path("slug") slug: kotlin.String, @Query("search") search: kotlin.String? = null, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<DtoOrganizationUnion>


    /**
    * enum for parameter role
    */
    @Serializable
    enum class RoleListTopGroups(val value: kotlin.String) {
        @SerialName(value = "Guest") Guest("Guest"),
        @SerialName(value = "Reporter") Reporter("Reporter"),
        @SerialName(value = "Developer") Developer("Developer"),
        @SerialName(value = "Master") Master("Master"),
        @SerialName(value = "Owner") Owner("Owner")
    }

    /**
     * GET user/groups
     * 获取顶层组织列表。Get top-level organizations.
     * 获取当前用户拥有权限的顶层组织列表。 Get top-level organizations list that the current user has access to. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param search 按组织筛选。Filter by organizations. (optional)
     * @param role 按角色筛选。Filter by role. (optional)
     * @return [kotlin.collections.List<DtoOrganizationAccess>]
     */
    @GET("user/groups")
    suspend fun listTopGroups(@Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("search") search: kotlin.String? = null, @Query("role") role: RoleListTopGroups? = null): kotlin.collections.List<DtoOrganizationAccess>

    /**
     * PATCH {group}/-/git-group-settings/branch-protections/{id}
     * 更新根组织保护分支规则。Update group branch protection rule.
     * 根据规则 ID 更新根组织下的一条保护分支规则配置。 Update a branch protection rule under the root organization by rule ID. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 404: Not Found
     *  - 422: Unprocessable Entity
     *  - 500: Internal Server Error
     *
     * @param group 组织名称。仅允许在根组织节点操作。Group name. Only allowed at the root organization node.
     * @param id 保护分支规则唯一标识符。Branch protection rule unique identifier.
     * @param request 保护分支规则配置。Branch protection rule configuration.
     * @return [Unit]
     */
    @PATCH("{group}/-/git-group-settings/branch-protections/{id}")
    suspend fun patchGroupBranchProtection(@Path("group") group: kotlin.String, @Path("id") id: kotlin.String, @Body request: ApiBranchProtection)

    /**
     * POST {group}/-/git-group-settings/branch-protections
     * 创建根组织保护分支规则。Create group branch protection rule.
     * 在根组织下创建一条保护分支规则，用于限制推送与合并、防止分支被删除。每个组织最多可创建 10 条规则。 Create a branch protection rule under the root organization. Up to 10 rules per organization. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *  - 403: Forbidden
     *  - 422: Unprocessable Entity
     *  - 500: Internal Server Error
     *
     * @param group 组织名称。仅允许在根组织节点操作。Group name. Only allowed at the root organization node.
     * @param request 保护分支规则配置。Branch protection rule configuration.
     * @return [Unit]
     */
    @POST("{group}/-/git-group-settings/branch-protections")
    suspend fun postGroupBranchProtection(@Path("group") group: kotlin.String, @Body request: ApiBranchProtection)

    /**
     * POST {group}/-/transfer
     * 转移组织。Transfer an organization.
     * 将组织转移到目标父组织下。根组织不支持转移。 Transfer the organization to a target parent organization. Root organizations cannot be transferred. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param request 请求参数。Request body.
     * @return [Unit]
     */
    @POST("{group}/-/transfer")
    suspend fun transferGroup(@Path("group") group: kotlin.String, @Body request: DtoTransferSlugReq)

    /**
     * PUT {slug}/-/settings
     * 更新组织配置。Update organization configuration.
     * 修改组织的安全设置，包括成员可见性、子组织可见性、邮箱验证等。 Modify organization security settings, including member visibility, sub-organization visibility, email verification, etc. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param slug 资源路径。Resource slug.
     * @param request 要更新的组织信息。Group information to update.
     * @return [Unit]
     */
    @PUT("{slug}/-/settings")
    suspend fun updateGroupSetting(@Path("slug") slug: kotlin.String, @Body request: DtoGroupSettingReq)

    /**
     * PUT {group}
     * 更新组织信息。Update organization information.
     * 可更新的内容为：组织描述、组织展示名称、组织网站、组织联系邮箱。 Updatable fields: organization description, display name, website, and contact email. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param group 资源路径。Resource slug.
     * @param request 要更新的组织信息。Group information to update.
     * @return [Unit]
     */
    @PUT("{group}")
    suspend fun updateOrganization(@Path("group") group: kotlin.String, @Body request: DtoUpdateGroupReq)

    /**
     * POST {group}/-/upload/logos
     * 上传 Logo。Upload logo.
     * 获取上传文件的 URL，使用 PUT 流式上传。 Get the upload URL for the file. Use PUT to initiate a streaming upload. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  group-manage:rw
     * Responses:
     *  - 200: OK
     *
     * @param group 组织。Group.
     * @param request 上传请求参数。Upload request params.
     * @return [DtoUploadAssetsResponse]
     */
    @POST("{group}/-/upload/logos")
    suspend fun uploadLogos(@Path("group") group: kotlin.String, @Body request: DtoUploadRequestParams): DtoUploadAssetsResponse

}
