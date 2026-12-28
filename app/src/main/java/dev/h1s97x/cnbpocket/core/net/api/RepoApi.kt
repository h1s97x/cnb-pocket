package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.RepoCard
import retrofit2.http.GET
import retrofit2.http.Path

interface RepoApi {
    @GET("{repo}")
    suspend fun repository(@Path("repo", encoded = true) repo: String): RepoCard
}
