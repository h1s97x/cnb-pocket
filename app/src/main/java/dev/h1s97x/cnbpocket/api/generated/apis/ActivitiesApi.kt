package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoActivityCalendarDate
import dev.h1s97x.cnbpocket.api.generated.models.DtoActivityDate
import dev.h1s97x.cnbpocket.api.generated.models.DtoUsersResult

interface ActivitiesApi {
    /**
     * GET users/{username}/activities
     * 获取动态活跃详情。Get user activities.
     * 获取指定用户按日期汇总的动态活跃详情。 Get activity details aggregated by date for the specified user. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @param date 查询日期，格式 yyyyMM，或者 yyyyMMdd. Query date, format yyyyMM or yyyyMMdd. (optional)
     * @return [DtoActivityDate]
     */
    @GET("users/{username}/activities")
    suspend fun getUserActivitiesByDate(@Path("username") username: kotlin.String, @Query("date") date: kotlin.String? = null): DtoActivityDate

    /**
     * GET users/{username}/calendar
     * 获取活跃点日历。Get activity calendar.
     * 获取指定用户按年份的活跃点日历数据。 Get the activity calendar for the specified user by year. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: OK
     *
     * @param username 用户名。Username.
     * @param year 查询日期，格式 yyyy，不指定时查询最近一年. Query date, format yyyy, defaults to the past year. (optional)
     * @return [kotlin.collections.Map<kotlin.String, DtoActivityCalendarDate>]
     */
    @GET("users/{username}/calendar")
    suspend fun getUserCalendar(@Path("username") username: kotlin.String, @Query("year") year: kotlin.String? = null): kotlin.collections.Map<kotlin.String, DtoActivityCalendarDate>


    /**
    * enum for parameter activityType
    */
    @Serializable
    enum class ActivityTypeGetUserRepoActivityDetails(val value: kotlin.String) {
        @SerialName(value = "issue") issue("issue"),
        @SerialName(value = "pull_request") pull_request("pull_request"),
        @SerialName(value = "code_review") code_review("code_review")
    }

    /**
     * GET users/{username}/repo-activities/{activityType}
     * 获取仓库动态详情。Get repository activity details.
     * 按仓库和活动类型查询指定用户的动态详情。 Query activity details for the specified user by repository and activity type. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  account-engage:r
     * Responses:
     *  - 200: 返回 []dto.ActivityPullRequestDetail|[]dto.ActivityIssueDetail
     *
     * @param username 用户名。Username.
     * @param activityType 活动类型。Activity type.
     * @param slug 仓库路径. Repository path.
     * @param date 查询日期，格式 yyyyMM，或者 yyyyMMdd. Query date, format yyyyMM or yyyyMMdd.
     * @return [kotlin.collections.List<kotlin.Any>]
     */
    @GET("users/{username}/repo-activities/{activityType}")
    suspend fun getUserRepoActivityDetails(@Path("username") username: kotlin.String, @Path("activityType") activityType: kotlin.String, @Query("slug") slug: kotlin.String, @Query("date") date: kotlin.String): kotlin.collections.List<kotlin.Any>

    /**
     * GET {repo}/-/top-activity-users
     * 获取仓库 top 活跃用户。List the top active users.
     * 获取指定仓库近期贡献度最高的活跃用户。 Return the most active contributors of the specified repository. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param repo 仓库。Repo.
     * @param top 返回的用户个数。Number of users to return. (optional, default to 5)
     * @return [kotlin.collections.List<DtoUsersResult>]
     */
    @GET("{repo}/-/top-activity-users")
    suspend fun topContributors(@Path("repo", encoded = true) repo: kotlin.String, @Query("top") top: kotlin.Int? = 5): kotlin.collections.List<DtoUsersResult>

}
