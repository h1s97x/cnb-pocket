package dev.h1s97x.cnbpocket.core.net.api

import dev.h1s97x.cnbpocket.core.model.CommitStatuses
import dev.h1s97x.cnbpocket.core.model.IssueComment
import dev.h1s97x.cnbpocket.core.model.MergePullForm
import dev.h1s97x.cnbpocket.core.model.MergePullResult
import dev.h1s97x.cnbpocket.core.model.PostPullCommentForm
import dev.h1s97x.cnbpocket.core.model.PostPullReviewForm
import dev.h1s97x.cnbpocket.core.model.PullCommit
import dev.h1s97x.cnbpocket.core.model.PullFile
import dev.h1s97x.cnbpocket.core.model.PullRequest
import dev.h1s97x.cnbpocket.core.model.PullReview
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PullApi {
    @GET("{repo}/-/pulls")
    suspend fun pulls(
        @Path("repo", encoded = true) repo: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
        @Query("state") state: String? = null,
        @Query("order_by") orderBy: String = "-updated_at",
    ): List<PullRequest>

    @GET("{repo}/-/pulls/{number}")
    suspend fun pull(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
    ): PullRequest

    @GET("{repo}/-/pulls/{number}/files")
    suspend fun pullFiles(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
    ): List<PullFile>

    @GET("{repo}/-/pulls/{number}/comments")
    suspend fun pullComments(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
    ): List<IssueComment>

    @POST("{repo}/-/pulls/{number}/comments")
    suspend fun createPullComment(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Body form: PostPullCommentForm,
    ): IssueComment

    @GET("{repo}/-/pulls/{number}/commits")
    suspend fun pullCommits(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
    ): List<PullCommit>

    @GET("{repo}/-/pulls/{number}/commit-statuses")
    suspend fun pullCommitStatuses(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
    ): CommitStatuses

    @GET("{repo}/-/pulls/{number}/reviews")
    suspend fun pullReviews(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
    ): List<PullReview>

    /** 成功仅返回 201 与空体，需调用方按状态码判断。 */
    @POST("{repo}/-/pulls/{number}/reviews")
    suspend fun createPullReview(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Body form: PostPullReviewForm,
    ): Response<ResponseBody>

    @PUT("{repo}/-/pulls/{number}/merge")
    suspend fun mergePull(
        @Path("repo", encoded = true) repo: String,
        @Path("number") number: String,
        @Body form: MergePullForm,
    ): MergePullResult
}
