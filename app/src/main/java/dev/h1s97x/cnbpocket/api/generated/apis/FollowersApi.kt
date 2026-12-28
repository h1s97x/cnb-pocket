package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoUserFollowResult

interface FollowersApi {
    /**
     * GET users/{username}/followers
     * 获取粉丝列表。Get followers list.
     * 分页查询指定用户的粉丝列表。 Paginate the list of followers of the specified user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @return [kotlin.collections.List<DtoUserFollowResult>]
     */
    @GET("users/{username}/followers")
    suspend fun getFollowersByUserID(@Path("username") username: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<DtoUserFollowResult>

    /**
     * GET users/{username}/following
     * 获取关注人列表。Get following list.
     * 分页查询指定用户关注的其他用户列表。 Paginate the list of users followed by the specified user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @param page 分页页码。Pagination page number. (optional, default to 1)
     * @param pageSize 分页页大小。Pagination page size. (optional, default to 10)
     * @return [kotlin.collections.List<DtoUserFollowResult>]
     */
    @GET("users/{username}/following")
    suspend fun getFollowingByUserID(@Path("username") username: kotlin.String, @Query("page") page: kotlin.Int? = 1, @Query("page_size") pageSize: kotlin.Int? = 10): kotlin.collections.List<DtoUserFollowResult>

}
