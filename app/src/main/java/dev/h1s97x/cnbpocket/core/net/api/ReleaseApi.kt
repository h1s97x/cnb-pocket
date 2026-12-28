package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.Release
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

interface ReleaseApi {
    @GET("{repo}/-/releases")
    suspend fun releases(
        @Path("repo", encoded = true) repo: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
    ): List<Release>

    @GET("{repo}/-/releases/{release_id}")
    suspend fun release(
        @Path("repo", encoded = true) repo: String,
        @Path("release_id") releaseId: String,
    ): Release

    @Streaming

    @GET
    suspend fun download(@Url url: String): Response<ResponseBody>
}
