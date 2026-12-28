package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.RepoEvent
import retrofit2.http.GET
import retrofit2.http.Path

interface EventApi {
    @GET("events/{repo}/-/{date}")
    suspend fun events(
        @Path("repo", encoded = true) repo: String,
        @Path("date") date: String,
    ): List<RepoEvent>
}
