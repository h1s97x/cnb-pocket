package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.ApiGPGPublicKey
import dev.h1s97x.cnbpocket.api.generated.models.DieWebError
import dev.h1s97x.cnbpocket.api.generated.models.DtoTokenIntrospection
import dev.h1s97x.cnbpocket.api.generated.models.DtoUpdateUserInfoPayload
import dev.h1s97x.cnbpocket.api.generated.models.DtoUserEmails
import dev.h1s97x.cnbpocket.api.generated.models.DtoUsersResult

interface UsersApi {

    /**
    * enum for parameter sourceType
    */
    @Serializable
    enum class SourceTypeAutoCompleteSource(val value: kotlin.String) {
        @SerialName(value = "Group") Group("Group"),
        @SerialName(value = "Repo") Repo("Repo"),
        @SerialName(value = "RootGroup") RootGroup("RootGroup")
    }


    /**
    * enum for parameter access
    */
    @Serializable
    enum class AccessAutoCompleteSource(val value: kotlin.String) {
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
    enum class OrderByAutoCompleteSource(val value: kotlin.String) {
        @SerialName(value = "created_at") created_at("created_at"),
        @SerialName(value = "slug_path") slug_path("slug_path")
    }

    /**
     * GET user/autocomplete_source
     * 查询用户资源列表。List user resources.
     * 查询当前用户拥有指定权限的所有资源列表。 List all resources that the current user has specified permissions for. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param sourceType 来源类型。Source type. (optional, default to SourceType.Group)
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param search 按资源筛选。Filter by resources. (optional)
     * @param access 最小仓库权限，默认owner。Minima repository permissions (optional, default to Access.Owner)
     * @param orderBy 排序字段。Order field. (optional, default to OrderBy.created_at)
     * @param desc 排序顺序。Ordering. (optional, default to false)
     * @return [kotlin.collections.List<kotlin.String>]
     */
    @GET("user/autocomplete_source")
    suspend fun autoCompleteSource(@Query("source_type") sourceType: SourceTypeAutoCompleteSource? = SourceTypeAutoCompleteSource.Group, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("search") search: kotlin.String? = null, @Query("access") access: AccessAutoCompleteSource? = AccessAutoCompleteSource.Owner, @Query("order_by") orderBy: OrderByAutoCompleteSource? = OrderByAutoCompleteSource.created_at, @Query("desc") desc: kotlin.Boolean? = false): kotlin.collections.List<kotlin.String>

    /**
     * GET user
     * 获取用户详情。Get user details.
     * 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-profile:r
     * Responses:
     *  - 200: OK
     *
     * @return [DtoUsersResult]
     */
    @GET("user")
    suspend fun getUserInfo(): DtoUsersResult

    /**
     * GET users/{username}
     * 获取用户详情。Get user details.
     * 查询指定用户的个人资料信息。 Query the profile information of the specified user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-profile:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @return [DtoUsersResult]
     */
    @GET("users/{username}")
    suspend fun getUserInfoByName(@Path("username") username: kotlin.String): DtoUsersResult

    /**
     * GET user/token/introspect
     * 查询当前访问令牌信息（已废弃）。Introspect current access token (deprecated).
     * 已废弃，请改用 GET /user/whoami，确认无用量后下线。 Deprecated, use GET /user/whoami instead and removed once no usage remains. 返回当前请求所用访问令牌的令牌类型、所属用户账户名与 ID、委托方、权限范围列表、资源范围与过期时间，不支持平台令牌。 Return token type, owner username and ID, delegate, scopes, resource scope and expiry of the access token. Platform tokens are not supported.
     * Responses:
     *  - 200: OK
     *
     * @return [DtoTokenIntrospection]
     */
    @Deprecated("This api was deprecated")
    @GET("user/token/introspect")
    suspend fun introspectToken(): DtoTokenIntrospection

    /**
     * GET user/emails
     * 获取邮箱列表。Get email list.
     * 获取当前用户已验证的邮箱列表。 Get the list of verified emails for the current user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-email:r
     * Responses:
     *  - 200: 获取用户邮箱列表。List user emails.
     *
     * @return [DtoUserEmails]
     */
    @GET("user/emails")
    suspend fun listEmail(): DtoUserEmails

    /**
     * GET user/gpg-keys
     * 查询用户 GPG 密钥列表。List user GPG keys.
     * 分页查询当前认证用户的 GPG 公钥列表。通过关键词搜索密钥，返回每个密钥的 ID、指纹、邮箱等信息。 Paginate the current authenticated user&#39;s GPG public key list. Supports keyword search. Returns the ID, fingerprint, email, and other information for each key. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-profile:r
     * Responses:
     *  - 201: Created
     *  - 404: Not Found
     *  - 500: Internal Server Error
     *
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @param keyword GPG 搜索关键字。GPG search key. (optional)
     * @return [ApiGPGPublicKey]
     */
    @GET("user/gpg-keys")
    suspend fun listGPGKeys(@Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10, @Query("keyword") keyword: kotlin.String? = null): ApiGPGPublicKey

    /**
     * POST user
     * 更新用户资料。Update user profile.
     * 更新当前用户的个人资料信息（昵称、简介等）。 Update the profile information (nickname, bio, etc.) of the current user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-profile:rw
     * Responses:
     *  - 200: OK
     *
     * @param request 用户信息。User info.
     * @return [Unit]
     */
    @POST("user")
    suspend fun updateUserInfo(@Body request: DtoUpdateUserInfoPayload)

    /**
     * GET user/whoami
     * 查询当前访问令牌信息。Query current access token info.
     * 返回当前请求所用访问令牌的令牌类型、所属用户账户名与 ID、委托方、权限范围列表、资源范围与过期时间，不支持平台令牌。 Return token type, owner username and ID, delegate, scopes, resource scope and expiry of the access token. Platform tokens are not supported.
     * Responses:
     *  - 200: OK
     *
     * @return [DtoTokenIntrospection]
     */
    @GET("user/whoami")
    suspend fun whoAmI(): DtoTokenIntrospection

}
