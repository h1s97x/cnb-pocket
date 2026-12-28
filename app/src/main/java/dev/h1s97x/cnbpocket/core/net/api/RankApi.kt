package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.RankLanguageList
import dev.h1s97x.cnbpocket.core.model.RankResult
import retrofit2.http.GET
import retrofit2.http.Query

interface RankApi {
    @GET("ranks/repo/daily")
    suspend fun rankDaily(
        @Query("topN") topN: Int = 30,
        @Query("language") language: String? = null,
    ): RankResult

    @GET("ranks/repo/weekly")
    suspend fun rankWeekly(
        @Query("topN") topN: Int = 30,
        @Query("language") language: String? = null,
    ): RankResult

    @GET("ranks/repo/language-list")
    suspend fun rankLanguages(
        @Query("rankType") rankType: String = "daily",
    ): RankLanguageList
}
