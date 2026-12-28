package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.BuildLogsResult
import dev.h1s97x.cnbpocket.core.model.BuildStageResult
import dev.h1s97x.cnbpocket.core.model.BuildStatusResult
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface BuildApi {
    @GET("{repo}/-/build/logs")
    suspend fun buildHistory(
        @Path("repo", encoded = true) repo: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
    ): BuildLogsResult

    @GET("{repo}/-/build/status/{sn}")
    suspend fun buildStatus(
        @Path("repo", encoded = true) repo: String,
        @Path("sn") sn: String,
    ): BuildStatusResult

    @GET("{repo}/-/build/logs/stage/{sn}/{pipelineId}/{stageId}")
    suspend fun stageLog(
        @Path("repo", encoded = true) repo: String,
        @Path("sn") sn: String,
        @Path("pipelineId") pipelineId: String,
        @Path("stageId") stageId: String,
    ): BuildStageResult
}
