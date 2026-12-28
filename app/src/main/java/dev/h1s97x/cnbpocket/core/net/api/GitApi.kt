package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.Branch
import dev.h1s97x.cnbpocket.core.model.RepoContent
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface GitApi {
    @GET("{repo}/-/git/branches")
    suspend fun branches(
        @Path("repo", encoded = true) repo: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 50,
        @Query("query") query: String? = null,
    ): List<Branch>

    @GET("{repo}/-/git/contents")
    suspend fun rootContents(
        @Path("repo", encoded = true) repo: String,
        @Query("ref") ref: String? = null,
    ): RepoContent

    @GET("{repo}/-/git/contents/{file_path}")
    suspend fun pathContents(
        @Path("repo", encoded = true) repo: String,
        @Path("file_path", encoded = true) filePath: String,
        @Query("ref") ref: String? = null,
    ): RepoContent
}
