package dev.h1s97x.cnbpocket.data.repo

import android.net.Uri
import dev.h1s97x.cnbpocket.core.net.CnbClientFactory
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.net.cnbCall
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.model.Branch
import dev.h1s97x.cnbpocket.core.model.BuildLogsResult
import dev.h1s97x.cnbpocket.core.model.BuildRecord
import dev.h1s97x.cnbpocket.core.model.BuildStageResult
import dev.h1s97x.cnbpocket.core.model.BuildStatusResult
import dev.h1s97x.cnbpocket.core.model.CommitStatuses
import dev.h1s97x.cnbpocket.core.model.Issue
import dev.h1s97x.cnbpocket.core.model.IssueComment
import dev.h1s97x.cnbpocket.core.model.MergePullForm
import dev.h1s97x.cnbpocket.core.model.MergePullResult
import dev.h1s97x.cnbpocket.core.model.PatchIssueCommentForm
import dev.h1s97x.cnbpocket.core.model.PatchIssueForm
import dev.h1s97x.cnbpocket.core.model.PostIssueCommentForm
import dev.h1s97x.cnbpocket.core.model.PostIssueForm
import dev.h1s97x.cnbpocket.core.model.PostPullCommentForm
import dev.h1s97x.cnbpocket.core.model.PostPullReviewForm
import dev.h1s97x.cnbpocket.core.model.PullCommit
import dev.h1s97x.cnbpocket.core.model.PullFile
import dev.h1s97x.cnbpocket.core.model.PullRequest
import dev.h1s97x.cnbpocket.core.model.PullReview
import dev.h1s97x.cnbpocket.core.model.RepoCard
import dev.h1s97x.cnbpocket.core.model.RepoContent
import dev.h1s97x.cnbpocket.core.model.RepoFile
import dev.h1s97x.cnbpocket.core.model.RepoReadme
import dev.h1s97x.cnbpocket.core.model.readmeEntry
import dev.h1s97x.cnbpocket.core.model.Release
import java.util.Base64
import retrofit2.HttpException

class RepoRepository(
    private val clients: CnbClientFactory,
) {
    private fun api(session: CnbSession) = clients.api(session)
    private fun writeApi(session: CnbSession) = clients.writeApi(session)

    suspend fun repository(session: CnbSession, repo: String): RepoCard =
        cnbCall { api(session).repository(repo) }

    suspend fun issues(
        session: CnbSession,
        repo: String,
        state: String? = null,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<Issue> = cnbCall {
        api(session).issues(repo = repo, state = state, page = page, pageSize = pageSize)
    }

    /** 跨仓库的「我创建的 / 分配给我的」Issue。 */
    suspend fun myIssues(
        session: CnbSession,
        filter: String = "assigned",
        state: String? = null,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<Issue> = cnbCall {
        api(session).myIssues(page = page, pageSize = pageSize, filter = filter, state = state)
    }

    suspend fun createIssue(session: CnbSession, repo: String, title: String, body: String): Issue = cnbCall {
        writeApi(session).createIssue(repo, PostIssueForm(title = title, body = body))
    }

    /**
     * CNB 要求 state 与 state_reason 同时给出或同时省略，
     * 只给一个会被服务端拒绝，所以这里提前拦下。
     */
    suspend fun updateIssue(
        session: CnbSession,
        repo: String,
        number: String,
        title: String? = null,
        body: String? = null,
        state: String? = null,
        stateReason: String? = null,
    ): Issue {
        if ((state == null) != (stateReason == null)) {
            throw CnbException.InvalidInput("修改状态时必须同时给出状态和原因。")
        }
        if (state != null && state !in ISSUE_STATES) throw CnbException.InvalidInput("不支持的 Issue 状态：$state")
        if (stateReason != null && stateReason !in STATE_REASONS) {
            throw CnbException.InvalidInput("不支持的状态原因：$stateReason")
        }
        if (title == null && body == null && state == null) {
            throw CnbException.InvalidInput("没有要修改的内容。")
        }
        return cnbCall {
            writeApi(session).updateIssue(
                repo = repo,
                number = number,
                form = PatchIssueForm(title = title, body = body, state = state, stateReason = stateReason),
            )
        }
    }

    suspend fun addIssueComment(session: CnbSession, repo: String, number: String, body: String): IssueComment =
        cnbCall { writeApi(session).createIssueComment(repo, number, PostIssueCommentForm(body)) }

    suspend fun editIssueComment(
        session: CnbSession,
        repo: String,
        number: String,
        commentId: String,
        body: String,
    ): IssueComment = cnbCall {
        writeApi(session).updateIssueComment(repo, number, commentId, PatchIssueCommentForm(body))
    }

    suspend fun issueComment(
        session: CnbSession,
        repo: String,
        number: String,
        commentId: String,
    ): IssueComment = cnbCall { api(session).issueComment(repo, number, commentId) }

    suspend fun issue(session: CnbSession, repo: String, number: String): Issue = cnbCall {
        api(session).issue(repo = repo, number = number)
    }

    suspend fun issueComments(
        session: CnbSession,
        repo: String,
        number: String,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<IssueComment> = cnbCall {
        api(session).issueComments(repo = repo, number = number, page = page, pageSize = pageSize)
    }

    suspend fun pulls(
        session: CnbSession,
        repo: String,
        state: String? = null,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<PullRequest> = cnbCall {
        api(session).pulls(repo = repo, state = state, page = page, pageSize = pageSize)
    }

    suspend fun pull(session: CnbSession, repo: String, number: String): PullRequest = cnbCall {
        api(session).pull(repo = repo, number = number)
    }

    suspend fun pullFiles(session: CnbSession, repo: String, number: String): List<PullFile> = cnbCall {
        api(session).pullFiles(repo = repo, number = number)
    }

    suspend fun pullComments(
        session: CnbSession,
        repo: String,
        number: String,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<IssueComment> = cnbCall {
        api(session).pullComments(repo = repo, number = number, page = page, pageSize = pageSize)
    }

    suspend fun addPullComment(session: CnbSession, repo: String, number: String, body: String): IssueComment {
        if (body.isBlank()) throw CnbException.InvalidInput("评论内容不能为空。")
        return cnbCall { writeApi(session).createPullComment(repo, number, PostPullCommentForm(body)) }
    }

    suspend fun pullCommits(
        session: CnbSession,
        repo: String,
        number: String,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<PullCommit> = cnbCall {
        api(session).pullCommits(repo = repo, number = number, page = page, pageSize = pageSize)
    }

    suspend fun pullCommitStatuses(session: CnbSession, repo: String, number: String): CommitStatuses = cnbCall {
        api(session).pullCommitStatuses(repo = repo, number = number)
    }

    suspend fun pullReviews(
        session: CnbSession,
        repo: String,
        number: String,
        page: Int = 1,
        pageSize: Int = 30,
    ): List<PullReview> = cnbCall {
        api(session).pullReviews(repo = repo, number = number, page = page, pageSize = pageSize)
    }

    suspend fun submitPullReview(session: CnbSession, repo: String, number: String, event: String, body: String) {
        if (event !in REVIEW_EVENTS) throw CnbException.InvalidInput("不支持的评审类型：$event")
        if (event != "approve" && body.isBlank()) throw CnbException.InvalidInput("评审意见不能为空。")
        cnbCall {
            val response = writeApi(session).createPullReview(
                repo = repo,
                number = number,
                form = PostPullReviewForm(event = event, body = body.takeIf { it.isNotBlank() }),
            )
            response.body()?.close()
            if (!response.isSuccessful) throw HttpException(response)
        }
    }

    /** 不传 force：绕过分支保护只能在网页端由仓库所有者或管理员操作。 */
    suspend fun mergePull(
        session: CnbSession,
        repo: String,
        number: String,
        mergeStyle: String,
    ): MergePullResult {
        if (mergeStyle !in MERGE_STYLES) throw CnbException.InvalidInput("不支持的合并方式：$mergeStyle")
        val result = cnbCall { writeApi(session).mergePull(repo, number, MergePullForm(mergeStyle)) }
        if (!result.merged) throw CnbException.InvalidInput(result.message ?: "CNB 拒绝了这次合并。")
        return result
    }

    suspend fun releases(session: CnbSession, repo: String, page: Int = 1, pageSize: Int = 30): List<Release> =
        cnbCall { api(session).releases(repo = repo, page = page, pageSize = pageSize) }

    suspend fun release(session: CnbSession, repo: String, releaseId: String): Release =
        cnbCall { api(session).release(repo = repo, releaseId = releaseId) }

    suspend fun buildHistory(session: CnbSession, repo: String, page: Int = 1, pageSize: Int = 30): BuildLogsResult =
        cnbCall { api(session).buildHistory(repo = repo, page = page, pageSize = pageSize) }

    suspend fun buildStatus(session: CnbSession, repo: String, sn: String): BuildStatusResult = cnbCall {
        api(session).buildStatus(repo = repo, sn = sn)
    }

    /** 状态接口不带分支和提交，只能回历史里按构建号找；找不到就返回 null。 */
    suspend fun buildRecord(session: CnbSession, repo: String, sn: String): BuildRecord? {
        repeat(BUILD_RECORD_PAGES) { index ->
            val records = buildHistory(session, repo, index + 1, BUILD_PAGE_SIZE).data
            records.firstOrNull { it.sn == sn }?.let { return it }
            if (records.size < BUILD_PAGE_SIZE) return null
        }
        return null
    }

    suspend fun stageLog(
        session: CnbSession,
        repo: String,
        sn: String,
        pipelineId: String,
        stageId: String,
    ): BuildStageResult = cnbCall {
        api(session).stageLog(repo = repo, sn = sn, pipelineId = pipelineId, stageId = stageId)
    }

    suspend fun branches(
        session: CnbSession,
        repo: String,
        page: Int = 1,
        pageSize: Int = 50,
        query: String? = null,
    ): List<Branch> = cnbCall {
        api(session).branches(repo = repo, page = page, pageSize = pageSize, query = query)
    }

    /** path 为空表示仓库根目录。 */
    suspend fun contents(
        session: CnbSession,
        repo: String,
        path: String? = null,
        ref: String? = null,
    ): RepoContent = cnbCall {
        val api = api(session)
        if (path.isNullOrBlank()) api.rootContents(repo, ref) else api.pathContents(repo, encodePath(path), ref)
    }

    suspend fun readme(session: CnbSession, repo: String, ref: String? = null): RepoReadme {
        val directory = contents(session, repo, ref = ref)
        val entry = directory.readmeEntry()
        return RepoReadme(directory, entry?.let { file(session, repo, it.path, ref) })
    }

    suspend fun file(session: CnbSession, repo: String, path: String, ref: String? = null): RepoFile = cnbCall {
        decodeRepoFile(api(session).pathContents(repo, encodePath(path), ref))
    }

    /** file_path 是通配路径段：保留斜杠、逐段编码，否则空格等字符会让 URL 解析失败。 */
    private fun encodePath(path: String): String =
        path.split('/').filter { it.isNotEmpty() }.joinToString("/") { Uri.encode(it) }

    private companion object {
        const val BUILD_PAGE_SIZE = 30
        const val BUILD_RECORD_PAGES = 3
        val ISSUE_STATES = setOf("open", "closed")
        val STATE_REASONS = setOf("completed", "not_planned", "reopened")
        val REVIEW_EVENTS = setOf("approve", "comment", "request_changes")
        val MERGE_STYLES = setOf("merge", "squash", "rebase", "fast_forward")
    }
}

internal const val DIRECTORY_FILE_REASON = "这是目录。"

private const val MAX_PREVIEW_BYTES = 512L * 1024
private const val MAX_PREVIEW_CHARS = 120_000
private const val BINARY_SNIFF_BYTES = 4096

internal fun decodeRepoFile(content: RepoContent): RepoFile {
    val path = content.path
    val size = content.lfsSize ?: content.size
    when (content.type) {
        "lfs" -> return RepoFile(path, size, null, unsupportedReason = "这是 LFS 文件，暂不支持预览。")
        "tree" -> return RepoFile(path, size, null, unsupportedReason = DIRECTORY_FILE_REASON)
        "empty" -> return RepoFile(path, size, text = "")
    }
    if (size > MAX_PREVIEW_BYTES) {
        return RepoFile(path, size, null, unsupportedReason = "文件超过 ${MAX_PREVIEW_BYTES / 1024} KB，暂不支持预览。")
    }
    val encoded = content.content
    if (encoded.isNullOrEmpty()) return RepoFile(path, size, text = "")
    val bytes = try {
        Base64.getDecoder().decode(encoded)
    } catch (_: IllegalArgumentException) {
        return RepoFile(path, size, null, unsupportedReason = "文件内容无法解码。")
    }
    if (bytes.take(BINARY_SNIFF_BYTES).any { it == 0.toByte() }) {
        return RepoFile(path, size, null, unsupportedReason = "看起来是二进制文件，暂不支持预览。")
    }
    val text = bytes.decodeToString()
    if (text.isEmpty()) return RepoFile(path, size, text = "")
    val truncated = text.length > MAX_PREVIEW_CHARS
    return RepoFile(
        path = path,
        size = size,
        text = if (truncated) text.take(MAX_PREVIEW_CHARS) else text,
        truncated = truncated,
    )
}
