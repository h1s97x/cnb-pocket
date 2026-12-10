package dev.h1s97x.cnbpocket.core.net

import dev.h1s97x.cnbpocket.data.model.Branch
import dev.h1s97x.cnbpocket.data.model.BuildLogsResult
import dev.h1s97x.cnbpocket.data.model.BuildStageResult
import dev.h1s97x.cnbpocket.data.model.BuildStatusResult
import dev.h1s97x.cnbpocket.data.model.CnbUser
import dev.h1s97x.cnbpocket.data.model.CommitStatuses
import dev.h1s97x.cnbpocket.data.model.Issue
import dev.h1s97x.cnbpocket.data.model.IssueComment
import dev.h1s97x.cnbpocket.data.model.MergePullForm
import dev.h1s97x.cnbpocket.data.model.MergePullResult
import dev.h1s97x.cnbpocket.data.model.PatchIssueCommentForm
import dev.h1s97x.cnbpocket.data.model.PatchIssueForm
import dev.h1s97x.cnbpocket.data.model.PostIssueCommentForm
import dev.h1s97x.cnbpocket.data.model.PostIssueForm
import dev.h1s97x.cnbpocket.data.model.PostPullCommentForm
import dev.h1s97x.cnbpocket.data.model.PostPullReviewForm
import dev.h1s97x.cnbpocket.data.model.PullCommit
import dev.h1s97x.cnbpocket.data.model.PullFile
import dev.h1s97x.cnbpocket.data.model.PullRequest
import dev.h1s97x.cnbpocket.data.model.PullReview
import dev.h1s97x.cnbpocket.data.model.RankLanguageList
import dev.h1s97x.cnbpocket.data.model.RankResult
import dev.h1s97x.cnbpocket.data.model.RepoCard
import dev.h1s97x.cnbpocket.data.model.RepoContent
import dev.h1s97x.cnbpocket.data.model.RepoEvent
import dev.h1s97x.cnbpocket.data.model.Release
import dev.h1s97x.cnbpocket.data.model.TokenInfo
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import retrofit2.http.Url

/**
 * M0 + M1 用到的端点，手写即可。
 *
 * 全量 273 个 operation 不要手抄：`https://api.cnb.cool/swagger.json` 可直接用
 * openapi-generator 生成，命令见 README。写入操作变多后再换成生成物。
 */
interface CnbApi {

    @GET("user")
    suspend fun currentUser(): CnbUser

    @GET("user/token/introspect")
    suspend fun tokenInfo(): TokenInfo

    /** 分页统一是 `page` + `page_size`（后端 clamp 到 10..100），没有 cursor。 */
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

    @GET("{repo}")
    suspend fun repository(@Path("repo", encoded = true) repo: String): RepoCard

    @GET("{repo}/-/issues")
    suspend fun issues(
        @Path("repo", encoded = true) repo: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 30,
        @Query("state") state: String? = null,
        @Query("order_by") orderBy: String = "-updated_at",
    ): List<Issue>

    /** 跨仓库的「我创建的 / 分配给我的」Issue，返回体带 repo 字段。 */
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

    /** 成功时只回 201 和空体，所以拿原始响应自己判状态码。 */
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

    @GET("events/{repo}/-/{date}")
    suspend fun events(
        @Path("repo", encoded = true) repo: String,
        @Path("date") date: String,
    ): List<RepoEvent>
}
