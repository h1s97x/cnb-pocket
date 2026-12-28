package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.core.model.RepoCard
import dev.h1s97x.cnbpocket.core.model.TokenInfo
import retrofit2.http.GET
import retrofit2.http.Query

interface UserApi {
    @GET("user")
    suspend fun currentUser(): CnbUser

    @GET("user/token/introspect")
    suspend fun tokenInfo(): TokenInfo

    /** 分页使用 `page` + `page_size`（后端限制 10..100），无 cursor。 */
    @GET("user/repos")
    suspend fun myRepos(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
        @Query("search") search: String? = null,
        @Query("role") role: String = "Owner",
        @Query("order_by") orderBy: String = "last_updated_at",
        @Query("desc") desc: Boolean = true,
    ): List<RepoCard>

    @GET("user/stared-repos")
    suspend fun starredRepos(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
    ): List<RepoCard>
}
