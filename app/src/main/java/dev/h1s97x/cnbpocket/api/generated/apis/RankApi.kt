package dev.h1s97x.cnbpocket.api.generated.apis

import dev.h1s97x.cnbpocket.api.generated.infrastructure.CollectionFormats.*
import retrofit2.http.*
import retrofit2.Response
import okhttp3.RequestBody
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import dev.h1s97x.cnbpocket.api.generated.models.DtoGetRankResult
import dev.h1s97x.cnbpocket.api.generated.models.DtoRankLanguageList

interface RankApi {

    /**
    * enum for parameter rankType
    */
    @Serializable
    enum class RankTypeGetLanguageList(val value: kotlin.String) {
        @SerialName(value = "daily") daily("daily"),
        @SerialName(value = "weekly") weekly("weekly"),
        @SerialName(value = "monthly") monthly("monthly"),
        @SerialName(value = "annual") annual("annual")
    }

    /**
     * GET ranks/repo/language-list
     * 获取排行榜语言。Get ranking languages.
     * 获取排行榜中可用的编程语言列表。 Get the list of programming languages available in the ranking. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param rankType 排行榜类型。Leaderboard type.
     * @param date 日期。Date. (optional)
     * @return [DtoRankLanguageList]
     */
    @GET("ranks/repo/language-list")
    suspend fun getLanguageList(@Query("rankType") rankType: RankTypeGetLanguageList, @Query("date") date: kotlin.String? = null): DtoRankLanguageList


    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetRepoAnnualRank(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }

    /**
     * GET ranks/repo/annual
     * 获取公仓年榜。Get annual public repo ranking.
     * 获取公开仓库的年度排行榜。 Get the annual ranking of public repositories. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param language 语言。Programming language. (optional, default to "all-languages")
     * @param flags 仓库类型。Repository type. (optional)
     * @param year 年榜年份，格式为2006，不填默认为本年. Annual ranking year, format 2006, defaults to current year. (optional)
     * @param topN 排行前n名。Top N in ranking. (optional, default to 100)
     * @return [DtoGetRankResult]
     */
    @GET("ranks/repo/annual")
    suspend fun getRepoAnnualRank(@Query("language") language: kotlin.String? = "all-languages", @Query("flags") flags: FlagsGetRepoAnnualRank? = null, @Query("year") year: kotlin.String? = null, @Query("topN") topN: kotlin.Int? = 100): DtoGetRankResult


    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetRepoDailyRank(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }

    /**
     * GET ranks/repo/daily
     * 获取公仓日榜。Get daily public repo ranking.
     * 获取公开仓库的每日排行榜。 Get the daily ranking of public repositories. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param language 语言。Programming language. (optional, default to "all-languages")
     * @param flags 仓库类型。Repository type. (optional)
     * @param date 日榜日期，默认为昨天. Daily ranking date, defaults to yesterday. (optional)
     * @param topN 排行前n名。Top N in ranking. (optional, default to 100)
     * @return [DtoGetRankResult]
     */
    @GET("ranks/repo/daily")
    suspend fun getRepoDailyRank(@Query("language") language: kotlin.String? = "all-languages", @Query("flags") flags: FlagsGetRepoDailyRank? = null, @Query("date") date: kotlin.String? = null, @Query("topN") topN: kotlin.Int? = 100): DtoGetRankResult


    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetRepoMonthlyRank(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }

    /**
     * GET ranks/repo/monthly
     * 获取公仓月榜。Get monthly public repo ranking.
     * 获取公开仓库的每月排行榜。 Get the monthly ranking of public repositories. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param language 语言。Programming language. (optional, default to "all-languages")
     * @param flags 仓库类型。Repository type. (optional)
     * @param month 月榜月份，格式为200601，不填默认为本月. Monthly ranking month, format 200601, defaults to current month. (optional)
     * @param topN 排行前n名。Top N in ranking. (optional, default to 100)
     * @return [DtoGetRankResult]
     */
    @GET("ranks/repo/monthly")
    suspend fun getRepoMonthlyRank(@Query("language") language: kotlin.String? = "all-languages", @Query("flags") flags: FlagsGetRepoMonthlyRank? = null, @Query("month") month: kotlin.String? = null, @Query("topN") topN: kotlin.Int? = 100): DtoGetRankResult


    /**
    * enum for parameter flags
    */
    @Serializable
    enum class FlagsGetRepoWeeklyRank(val value: kotlin.String) {
        @SerialName(value = "KnowledgeBase") KnowledgeBase("KnowledgeBase"),
        @SerialName(value = "NPC") NPC("NPC"),
        @SerialName(value = "Skills") Skills("Skills")
    }

    /**
     * GET ranks/repo/weekly
     * 获取公仓周榜。Get weekly public repo ranking.
     * 获取公开仓库的每周排行榜。 Get the weekly ranking of public repositories. 访问令牌调用此接口需包含以下权限。Required permissions for access token.  repo-basic-info:r
     * Responses:
     *  - 200: OK
     *
     * @param language 语言。Programming language. (optional, default to "all-languages")
     * @param flags 仓库类型。Repository type. (optional)
     * @param start 周榜周一日期，格式为20060102，不填默认为本周. Weekly ranking Monday date, format 20060102, defaults to current week. (optional)
     * @param topN 排行前n名。Top N in ranking. (optional, default to 100)
     * @return [DtoGetRankResult]
     */
    @GET("ranks/repo/weekly")
    suspend fun getRepoWeeklyRank(@Query("language") language: kotlin.String? = "all-languages", @Query("flags") flags: FlagsGetRepoWeeklyRank? = null, @Query("start") start: kotlin.String? = null, @Query("topN") topN: kotlin.Int? = 100): DtoGetRankResult

}
