package dev.h1s97x.cnbpocket.ui.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.IssueDraft
import dev.h1s97x.cnbpocket.core.store.IssueDraftKey
import dev.h1s97x.cnbpocket.core.store.IssueDraftStore
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.requestResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class IssueEditorMode(val label: String) {
    CREATE("新建 Issue"),
    EDIT("编辑 Issue"),
    COMMENT("回复"),
    EDIT_COMMENT("编辑评论"),
}

data class IssueEditorUiState(
    val title: String = "",
    val body: String = "",
    val loading: Boolean = true,
    val submitting: Boolean = false,
    val error: String? = null,
    val loadFailed: Boolean = false,
    /** 请求已发出但结果未知：必须用户核对后手动重试，不能自动重发。 */
    val uncertain: Boolean = false,
    val savedNumber: String? = null,
)

class IssueEditorViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val mode: IssueEditorMode,
    private val number: String?,
    private val commentId: String?,
    private val repositories: RepoRepository,
    auth: AuthRepository,
    private val drafts: IssueDraftStore,
) : ViewModel() {

    private val _state = MutableStateFlow(IssueEditorUiState())
    val state = _state.asStateFlow()
    private val loadRequests = RequestExecutor(viewModelScope)
    private var submitJob: Job? = null

    private val draftKey: IssueDraftKey? = auth.username()?.let { username ->
        IssueDraftKey(
            hostId = session.host.id,
            username = username,
            repo = repoPath,
            mode = mode.name,
            number = number.orEmpty(),
            commentId = commentId.orEmpty(),
        )
    }

    init {
        load()
    }

    fun retryLoad() {
        _state.update { it.copy(loading = true, loadFailed = false, error = null) }
        load()
    }

    fun onTitleChange(value: String) {
        _state.update { it.copy(title = value) }
        persist()
    }

    fun onBodyChange(value: String) {
        _state.update { it.copy(body = value) }
        persist()
    }

    fun submit() {
        val current = _state.value
        if (current.loading || current.submitting || current.uncertain) return
        val problem = validate(current)
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        submitJob?.cancel()
        submitJob = viewModelScope.launch {
            _state.update { it.copy(submitting = true, error = null) }
            val result = requestResult { write(current) }
            result.fold(
                onSuccess = { saved ->
                    draftKey?.let(drafts::clear)
                    _state.update { it.copy(submitting = false, savedNumber = saved) }
                },
                onFailure = { error ->
                    val uncertain = isUncertain(error)
                    _state.update { it.copy(submitting = false, error = message(error), uncertain = uncertain) }
                    persist(uncertain = uncertain)
                },
            )
        }
    }

    /** 用户已回到页面核对、确认没有提交成功时才允许重发。 */
    fun retryAfterCheck() {
        if (!_state.value.uncertain) return
        _state.update { it.copy(uncertain = false, error = null) }
        persist(uncertain = false)
        submit()
    }

    private fun load() {
        val draft = draftKey?.let(drafts::load)
        if (draft != null && (draft.title.isNotBlank() || draft.body.isNotBlank() || draft.uncertain)) {
            _state.update {
                it.copy(title = draft.title, body = draft.body, uncertain = draft.uncertain, loading = false)
            }
            return
        }
        when (mode) {
            IssueEditorMode.CREATE, IssueEditorMode.COMMENT -> _state.update { it.copy(loading = false) }
            IssueEditorMode.EDIT -> loadRequests.execute(
                block = { repositories.issue(session, repoPath, requireNotNull(number)) },
                onResult = { result ->
                    _state.update {
                        it.copy(
                            loading = false,
                            loadFailed = result.isFailure,
                            title = result.getOrNull()?.title ?: it.title,
                            body = result.getOrNull()?.body ?: it.body,
                            error = result.exceptionOrNull()?.let(::message),
                        )
                    }
                },
            )
            IssueEditorMode.EDIT_COMMENT -> loadRequests.execute(
                block = {
                    repositories.issueComment(session, repoPath, requireNotNull(number), requireNotNull(commentId))
                },
                onResult = { result ->
                    _state.update {
                        it.copy(
                            loading = false,
                            loadFailed = result.isFailure,
                            body = result.getOrNull()?.body ?: it.body,
                            error = result.exceptionOrNull()?.let(::message),
                        )
                    }
                },
            )
        }
    }

    private suspend fun write(state: IssueEditorUiState): String = when (mode) {
        IssueEditorMode.CREATE ->
            repositories.createIssue(session, repoPath, state.title.trim(), state.body).number
        IssueEditorMode.EDIT ->
            repositories.updateIssue(
                session = session,
                repo = repoPath,
                number = requireNotNull(number),
                title = state.title.trim(),
                body = state.body,
            ).number
        IssueEditorMode.COMMENT -> {
            repositories.addIssueComment(session, repoPath, requireNotNull(number), state.body.trim())
            number.orEmpty()
        }
        IssueEditorMode.EDIT_COMMENT -> {
            repositories.editIssueComment(
                session = session,
                repo = repoPath,
                number = requireNotNull(number),
                commentId = requireNotNull(commentId),
                body = state.body.trim(),
            )
            number.orEmpty()
        }
    }

    private fun validate(state: IssueEditorUiState): String? = when (mode) {
        IssueEditorMode.CREATE, IssueEditorMode.EDIT ->
            if (state.title.trim().isEmpty()) "标题不能为空。" else null
        IssueEditorMode.COMMENT, IssueEditorMode.EDIT_COMMENT ->
            if (state.body.trim().isEmpty()) "内容不能为空。" else null
    }

    private fun persist(uncertain: Boolean = _state.value.uncertain) {
        val key = draftKey ?: return
        val current = _state.value
        if (!uncertain && current.title.isBlank() && current.body.isBlank()) {
            drafts.clear(key)
            return
        }
        drafts.save(
            key,
            IssueDraft(
                title = current.title,
                body = current.body,
                uncertain = uncertain,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    private fun message(error: Throwable): String =
        (error as? CnbException)?.message ?: "提交失败，请稍后重试。"

    private companion object {
        /**
         * 明确被拒（401/403/404/429/4xx、本地校验）才算失败；
         * 其余一律按「可能已经提交成功」处理，避免重复写入。
         */
        fun isUncertain(error: Throwable): Boolean = when (error) {
            is CnbException.Network, is CnbException.Unreadable -> true
            is CnbException.Server -> error.httpCode !in 400..499
            is CnbException -> false
            else -> true
        }
    }
}
