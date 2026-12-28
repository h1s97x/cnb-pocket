package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.Issue
import dev.h1s97x.cnbpocket.core.model.IssueComment
import dev.h1s97x.cnbpocket.core.model.PatchIssueCommentForm
import dev.h1s97x.cnbpocket.core.model.PatchIssueForm
import dev.h1s97x.cnbpocket.core.model.PostIssueCommentForm
import dev.h1s97x.cnbpocket.core.model.PostIssueForm
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface IssueApi {
    @GET("{repo}/-/issues")
    suspend fun issues(
        @Path("repo", encoded = true) repo: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
        @Query("state") state: String? = null,
        @Query("order_by") orderBy: String = "-updated_at",
    ): List<Issue>

    /** 查询跨仓库的「我创建的 / 分配给我的」Issue；响应包含所属仓库字段。 */
    @GET("user/issues")
    suspend fun myIssues(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
        @Query("filter") filter: String = "assigned",
        @Query("state") state: String? = null,
        @Query("order_by") orderBy: String = "-last_acted_at",
    ): List<Issue>

    @GET("{repo}/-/issues/{number}")
    suspend fun issue(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
    ): Issue

    @POST("{repo}/-/issues")
    suspend fun createIssue(
        @Path("repo", encoded = true) repo: String,
        @Body form: PostIssueForm,
    ): Issue

    @PATCH("{repo}/-/issues/{number}")
    suspend fun updateIssue(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Body form: PatchIssueForm,
    ): Issue

    @GET("{repo}/-/issues/{number}/comments")
    suspend fun issueComments(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
    ): List<IssueComment>

    @GET("{repo}/-/issues/{number}/comments/{comment_id}")
    suspend fun issueComment(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Path("comment_id") commentId: String,
    ): IssueComment

    @POST("{repo}/-/issues/{number}/comments")
    suspend fun createIssueComment(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Body form: PostIssueCommentForm,
    ): IssueComment

    @PATCH("{repo}/-/issues/{number}/comments/{comment_id}")
    suspend fun updateIssueComment(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Path("comment_id") commentId: String,
        @Body form: PatchIssueCommentForm,
    ): IssueComment
}
