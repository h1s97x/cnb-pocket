package dev.h1s97x.cnbpocket.ui.pull

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.net.isUncertainWrite
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.IssueDraft
import dev.h1s97x.cnbpocket.core.store.IssueDraftKey
import dev.h1s97x.cnbpocket.core.store.IssueDraftStore
import dev.h1s97x.cnbpocket.core.store.PullViewedKey
import dev.h1s97x.cnbpocket.core.store.PullViewedStore
import dev.h1s97x.cnbpocket.core.model.CommitStatuses
import dev.h1s97x.cnbpocket.core.model.IssueComment
import dev.h1s97x.cnbpocket.core.model.PullCommit
import dev.h1s97x.cnbpocket.core.model.PullFile
import dev.h1s97x.cnbpocket.core.model.PullRequest
import dev.h1s97x.cnbpocket.core.model.PullReview
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.requestResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PullTab(val label: String) {
    OVERVIEW("概览"),
    DISCUSSION("讨论"),
    COMMITS("提交"),
    FILES("文件"),
    CHECKS("检查"),
}

enum class ReviewEvent(val label: String, val apiEvent: String) {
    APPROVE("批准", "approve"),
    REQUEST_CHANGES("请求修改", "request_changes"),
    COMMENT("仅评论", "comment"),
}

enum class MergeStyle(val label: String, val apiStyle: String) {
    MERGE("合并提交", "merge"),
    SQUASH("压缩成一个提交", "squash"),
    REBASE("变基合并", "rebase"),
    FAST_FORWARD("快进合并", "fast_forward"),
}

data class PullDetailUiState(
    val pull: UiState<PullRequest> = UiState.Loading,
    val tab: PullTab = PullTab.OVERVIEW,
    val comments: UiState<List<IssueComment>> = UiState.Loading,
    val commentsHasMore: Boolean = false,
    val loadingMoreComments: Boolean = false,
    val loadMoreError: String? = null,
    val refreshError: String? = null,
    val reviews: UiState<List<PullReview>> = UiState.Loading,
    val commits: UiState<List<PullCommit>> = UiState.Loading,
    val files: UiState<List<PullFile>> = UiState.Loading,
    val statuses: UiState<CommitStatuses> = UiState.Loading,
    val viewed: Set<String> = emptySet(),
    val expandedFile: String? = null,
    val commentBody: String = "",
    val commentSubmitting: Boolean = false,
    val commentError: String? = null,
    val commentUncertain: Boolean = false,
    val reviewBody: String = "",
    val reviewSubmitting: Boolean = false,
    val reviewError: String? = null,
    val reviewUncertain: Boolean = false,
    val mergeSubmitting: Boolean = false,
    val mergeError: String? = null,
    val mergeUncertain: Boolean = false,
)

/** 合并被挡住时给一句能行动的解释；没有阻塞时返回 null。 */
fun blockedReason(pull: PullRequest): String? = when {
    pull.isMerged || pull.state == "merged" -> null
    pull.isWip -> "这是 WIP（草稿）状态，先在网页端取消 WIP 再合并。"
    pull.blockedOn == "code_conflict" || pull.mergeableState == "conflict" -> "存在代码冲突，需要先解决冲突。"
    pull.blockedOn == "no_merge_base" || pull.mergeableState == "no-merge-base" ->
        "源分支和目标分支没有共同祖先，无法合并。"
    pull.blockedOn == "status_check" -> "状态检查还没通过。"
    pull.blockedOn == "waiting_review" -> "还在等待评审通过。"
    pull.blockedOn == "internal_error" -> "CNB 计算可合并状态时出错，稍后重试。"
    pull.mergeableState == "checking" -> "正在计算可合并状态，稍后再试。"
    pull.mergeableState == "merging" -> "正在合并中。"
    else -> null
}

class PullDetailViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val number: String,
    private val repositories: RepoRepository,
    auth: AuthRepository,
    private val drafts: IssueDraftStore,
    private val viewedStore: PullViewedStore,
) : ViewModel() {

    private val _state = MutableStateFlow(PullDetailUiState())
    val state = _state.asStateFlow()

    private val username = auth.username()
    private val pullRequests = RequestExecutor(viewModelScope)
    private val commentRequests = RequestExecutor(viewModelScope)
    private val reviewRequests = RequestExecutor(viewModelScope)
    private val commitRequests = RequestExecutor(viewModelScope)
    private val fileRequests = RequestExecutor(viewModelScope)
    private val statusRequests = RequestExecutor(viewModelScope)
    private var commentPage = 1
    private var writeJob: Job? = null
    private var pendingReviewEvent: ReviewEvent? = null
    private var pendingMergeStyle: MergeStyle? = null

    init {
        restoreDrafts()
        refresh()
    }

    fun refresh() {
        commentPage = 1
        val current = _state.value
        val keepPull = current.pull is UiState.Ready
        val keepComments = current.comments is UiState.Ready
        val keepReviews = current.reviews is UiState.Ready
        val keepCommits = current.commits is UiState.Ready
        val keepFiles = current.files is UiState.Ready
        val keepStatuses = current.statuses is UiState.Ready
        _state.update {
            it.copy(
                pull = if (keepPull) it.pull else UiState.Loading,
                comments = if (keepComments) it.comments else UiState.Loading,
                commentsHasMore = if (keepComments) it.commentsHasMore else false,
                loadingMoreComments = false,
                loadMoreError = null,
                refreshError = null,
                reviews = if (keepReviews) it.reviews else UiState.Loading,
                commits = if (keepCommits) it.commits else UiState.Loading,
                files = if (keepFiles) it.files else UiState.Loading,
                statuses = if (keepStatuses) it.statuses else UiState.Loading,
                expandedFile = if (keepFiles) it.expandedFile else null,
            )
        }
        loadPull(keepPull)
        loadComments(keepComments)
        loadReviews(keepReviews)
        loadCommits(keepCommits)
        loadFiles(keepFiles)
        loadStatuses(keepStatuses)
    }

    fun selectTab(tab: PullTab) {
        _state.update { it.copy(tab = tab) }
    }

    fun retryCurrentTab() {
        _state.update { it.copy(refreshError = null) }
        when (_state.value.tab) {
            PullTab.OVERVIEW -> loadReviews()
            PullTab.DISCUSSION -> retryComments()
            PullTab.COMMITS -> loadCommits()
            PullTab.FILES -> loadFiles()
            PullTab.CHECKS -> loadStatuses()
        }
    }

    fun toggleFile(path: String) {
        _state.update { it.copy(expandedFile = if (it.expandedFile == path) null else path) }
    }

    fun setViewed(path: String, viewed: Boolean) {
        val pull = (_state.value.pull as? UiState.Ready)?.value ?: return
        val key = viewedKey(pull) ?: return
        viewedStore.setViewed(key, path, viewed)
        _state.update { it.copy(viewed = viewedStore.viewed(key)) }
    }

    fun retryComments() {
        commentPage = 1
        _state.update { it.copy(comments = UiState.Loading, commentsHasMore = false, loadMoreError = null) }
        loadComments()
    }

    fun loadMoreComments() {
        val current = _state.value
        if (current.loadingMoreComments || !current.commentsHasMore) return
        val nextPage = commentPage + 1
        _state.update { it.copy(loadingMoreComments = true, loadMoreError = null) }
        commentRequests.execute(
            block = { repositories.pullComments(session, repoPath, number, nextPage, PAGE_SIZE) },
            onResult = { result ->
                _state.update { state ->
                    val existing = (state.comments as? UiState.Ready)?.value.orEmpty()
                    state.copy(
                        comments = result.fold(
                            onSuccess = { UiState.Ready((existing + it).distinctBy { comment -> comment.id }) },
                            onFailure = { UiState.Ready(existing) },
                        ),
                        commentsHasMore = if (result.isSuccess) {
                            result.getOrNull()?.size == PAGE_SIZE
                        } else {
                            state.commentsHasMore
                        },
                        loadingMoreComments = false,
                        loadMoreError = result.exceptionOrNull()?.let(::message),
                    )
                }
                if (result.isSuccess) commentPage = nextPage
            },
        )
    }

    fun onCommentChange(value: String) {
        _state.update { it.copy(commentBody = value) }
        persist(COMMENT_MODE, value, _state.value.commentUncertain)
    }

    fun submitComment() {
        val current = _state.value
        if (current.commentSubmitting || current.commentUncertain) return
        if (current.commentBody.isBlank()) {
            _state.update { it.copy(commentError = "评论内容不能为空。") }
            return
        }
        writeJob?.cancel()
        writeJob = viewModelScope.launch {
            _state.update { it.copy(commentSubmitting = true, commentError = null) }
            val result = requestResult {
                repositories.addPullComment(session, repoPath, number, current.commentBody.trim())
            }
            result.fold(
                onSuccess = {
                    draftKey(COMMENT_MODE)?.let(drafts::clear)
                    _state.update { it.copy(commentSubmitting = false, commentBody = "", commentError = null) }
                    retryComments()
                },
                onFailure = { error ->
                    val uncertain = error.isUncertainWrite
                    _state.update {
                        it.copy(
                            commentSubmitting = false,
                            commentError = message(error),
                            commentUncertain = uncertain,
                        )
                    }
                    persist(COMMENT_MODE, current.commentBody, uncertain)
                },
            )
        }
    }

    fun retryCommentAfterCheck() {
        if (!_state.value.commentUncertain) return
        _state.update { it.copy(commentUncertain = false, commentError = null) }
        persist(COMMENT_MODE, _state.value.commentBody, false)
        submitComment()
    }

    fun onReviewBodyChange(value: String) {
        _state.update { it.copy(reviewBody = value) }
        persist(REVIEW_MODE, value, _state.value.reviewUncertain)
    }

    fun submitReview(event: ReviewEvent) {
        val current = _state.value
        if (current.reviewSubmitting || current.reviewUncertain) return
        pendingReviewEvent = event
        writeJob?.cancel()
        writeJob = viewModelScope.launch {
            _state.update { it.copy(reviewSubmitting = true, reviewError = null) }
            val result = requestResult {
                repositories.submitPullReview(session, repoPath, number, event.apiEvent, current.reviewBody.trim())
            }
            result.fold(
                onSuccess = {
                    draftKey(REVIEW_MODE)?.let(drafts::clear)
                    _state.update { it.copy(reviewSubmitting = false, reviewBody = "", reviewError = null) }
                    loadReviews()
                },
                onFailure = { error ->
                    val uncertain = error.isUncertainWrite
                    _state.update {
                        it.copy(
                            reviewSubmitting = false,
                            reviewError = message(error),
                            reviewUncertain = uncertain,
                        )
                    }
                    persist(REVIEW_MODE, current.reviewBody, uncertain)
                },
            )
        }
    }

    fun retryReviewAfterCheck() {
        val event = pendingReviewEvent ?: return
        if (!_state.value.reviewUncertain) return
        _state.update { it.copy(reviewUncertain = false, reviewError = null) }
        persist(REVIEW_MODE, _state.value.reviewBody, false)
        submitReview(event)
    }

    fun merge(style: MergeStyle) {
        val current = _state.value
        if (current.mergeSubmitting || current.mergeUncertain) return
        pendingMergeStyle = style
        writeJob?.cancel()
        writeJob = viewModelScope.launch {
            _state.update { it.copy(mergeSubmitting = true, mergeError = null) }
            val result = requestResult { repositories.mergePull(session, repoPath, number, style.apiStyle) }
            result.fold(
                onSuccess = {
                    _state.update { it.copy(mergeSubmitting = false, mergeError = null) }
                    refresh()
                },
                onFailure = { error ->
                    val uncertain = error.isUncertainWrite
                    _state.update {
                        it.copy(mergeSubmitting = false, mergeError = message(error), mergeUncertain = uncertain)
                    }
                },
            )
        }
    }

    fun retryMergeAfterCheck() {
        val style = pendingMergeStyle ?: return
        if (!_state.value.mergeUncertain) return
        _state.update { it.copy(mergeUncertain = false, mergeError = null) }
        merge(style)
    }

    private fun loadPull(keepExisting: Boolean = false) {
        pullRequests.execute(
            block = { repositories.pull(session, repoPath, number) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { pull -> state.copy(pull = UiState.Ready(pull)) },
                        onFailure = { error ->
                            if (keepExisting && state.pull is UiState.Ready) {
                                state.copy(refreshError = state.refreshError ?: message(error))
                            } else {
                                state.copy(pull = UiState.Failed(error as? CnbException ?: CnbException.Network(error)))
                            }
                        },
                    )
                }
                result.getOrNull()?.let(::applyViewed)
            },
        )
    }

    private fun loadComments(keepExisting: Boolean = false) {
        commentRequests.execute(
            block = { repositories.pullComments(session, repoPath, number, 1, PAGE_SIZE) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { comments ->
                            state.copy(
                                comments = UiState.Ready(comments.distinctBy { it.id }),
                                commentsHasMore = comments.size == PAGE_SIZE,
                            )
                        },
                        onFailure = { error ->
                            if (keepExisting && state.comments is UiState.Ready) {
                                state.copy(refreshError = state.refreshError ?: message(error))
                            } else {
                                state.copy(
                                    comments = UiState.Failed(error as? CnbException ?: CnbException.Network(error)),
                                    commentsHasMore = false,
                                )
                            }
                        },
                    )
                }
            },
        )
    }

    private fun loadReviews(keepExisting: Boolean = false) {
        reviewRequests.execute(
            block = { repositories.pullReviews(session, repoPath, number) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { reviews ->
                            val deduped = reviews.distinctBy { review ->
                                review.id.ifBlank { review.createdAt.orEmpty() }
                            }
                            state.copy(reviews = UiState.Ready(deduped))
                        },
                        onFailure = { error ->
                            if (keepExisting && state.reviews is UiState.Ready) {
                                state.copy(refreshError = state.refreshError ?: message(error))
                            } else {
                                state.copy(reviews = UiState.Failed(error as? CnbException ?: CnbException.Network(error)))
                            }
                        },
                    )
                }
            },
        )
    }

    private fun loadCommits(keepExisting: Boolean = false) {
        commitRequests.execute(
            block = { repositories.pullCommits(session, repoPath, number) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { commits ->
                            state.copy(commits = UiState.Ready(commits.distinctBy { it.sha }))
                        },
                        onFailure = { error ->
                            if (keepExisting && state.commits is UiState.Ready) {
                                state.copy(refreshError = state.refreshError ?: message(error))
                            } else {
                                state.copy(commits = UiState.Failed(error as? CnbException ?: CnbException.Network(error)))
                            }
                        },
                    )
                }
            },
        )
    }

    private fun loadFiles(keepExisting: Boolean = false) {
        fileRequests.execute(
            block = { repositories.pullFiles(session, repoPath, number) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { files ->
                            state.copy(files = UiState.Ready(files.distinctBy { it.filename }))
                        },
                        onFailure = { error ->
                            if (keepExisting && state.files is UiState.Ready) {
                                state.copy(refreshError = state.refreshError ?: message(error))
                            } else {
                                state.copy(files = UiState.Failed(error as? CnbException ?: CnbException.Network(error)))
                            }
                        },
                    )
                }
            },
        )
    }

    private fun loadStatuses(keepExisting: Boolean = false) {
        statusRequests.execute(
            block = { repositories.pullCommitStatuses(session, repoPath, number) },
            onResult = { result ->
                _state.update { state ->
                    result.fold(
                        onSuccess = { statuses -> state.copy(statuses = UiState.Ready(statuses)) },
                        onFailure = { error ->
                            if (keepExisting && state.statuses is UiState.Ready) {
                                state.copy(refreshError = state.refreshError ?: message(error))
                            } else {
                                state.copy(statuses = UiState.Failed(error as? CnbException ?: CnbException.Network(error)))
                            }
                        },
                    )
                }
            },
        )
    }

    private fun applyViewed(pull: PullRequest) {
        val key = viewedKey(pull)
        _state.update { it.copy(viewed = key?.let(viewedStore::viewed).orEmpty()) }
    }

    /** head sha 变了就是新的一版，旧标记不再适用。 */
    private fun viewedKey(pull: PullRequest): PullViewedKey? {
        val user = username ?: return null
        val headSha = pull.head?.sha?.takeIf { it.isNotBlank() } ?: return null
        return PullViewedKey(
            hostId = session.host.id,
            username = user,
            repo = repoPath,
            number = number,
            headSha = headSha,
        )
    }

    private fun restoreDrafts() {
        val comment = draftKey(COMMENT_MODE)?.let(drafts::load)
        val review = draftKey(REVIEW_MODE)?.let(drafts::load)
        _state.update {
            it.copy(
                commentBody = comment?.body.orEmpty(),
                commentUncertain = comment?.uncertain == true,
                reviewBody = review?.body.orEmpty(),
                reviewUncertain = review?.uncertain == true,
            )
        }
    }

    private fun persist(mode: String, body: String, uncertain: Boolean) {
        val key = draftKey(mode) ?: return
        if (!uncertain && body.isBlank()) {
            drafts.clear(key)
            return
        }
        drafts.save(
            key,
            IssueDraft(body = body, uncertain = uncertain, updatedAt = System.currentTimeMillis()),
        )
    }

    private fun draftKey(mode: String): IssueDraftKey? = username?.let {
        IssueDraftKey(hostId = session.host.id, username = it, repo = repoPath, mode = mode, number = number)
    }

    private fun message(error: Throwable): String =
        (error as? CnbException)?.message ?: "操作失败，请稍后重试。"

    private companion object {
        const val PAGE_SIZE = 30
        const val COMMENT_MODE = "PULL_COMMENT"
        const val REVIEW_MODE = "PULL_REVIEW"
    }
}
