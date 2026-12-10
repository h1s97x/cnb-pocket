package dev.h1s97x.cnbpocket.ui.work

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.Issue
import dev.h1s97x.cnbpocket.data.model.IssueComment
import dev.h1s97x.cnbpocket.data.model.PullFile
import dev.h1s97x.cnbpocket.data.model.PullRequest
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.DetailCard
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.InlineAsyncContent
import dev.h1s97x.cnbpocket.ui.components.LabelFlow
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.MarkdownContent
import dev.h1s97x.cnbpocket.ui.components.SectionHeading
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkDetailScreen(
    session: CnbSession,
    repoPath: String,
    type: WorkType,
    number: String,
    repositories: RepoRepository,
    onBack: () -> Unit,
    currentUsername: String? = null,
    onEditIssue: (() -> Unit)? = null,
    onAddComment: (() -> Unit)? = null,
    onEditComment: ((String) -> Unit)? = null,
    refresh: Boolean = false,
    onRefreshConsumed: () -> Unit = {},
    viewModel: WorkDetailViewModel = viewModel(factory = viewModelFactory {
        initializer { WorkDetailViewModel(session, repoPath, type, number, repositories) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(refresh) {
        if (refresh) {
            viewModel.refresh()
            onRefreshConsumed()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "#$number · ${type.label}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            repoPath,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = CnbMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
    ) { padding ->
        AsyncContent(
            state = state.detail,
            modifier = Modifier.padding(padding),
            onRetry = viewModel::refresh,
        ) { detail ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    when (detail) {
                        is WorkDetail.IssueDetail -> IssueDetailHeader(
                            issue = detail.issue,
                            onEdit = onEditIssue,
                        )
                        is WorkDetail.PullDetail -> PullDetailHeader(detail.pull)
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionHeading("评论")
                        if (detail is WorkDetail.IssueDetail && onAddComment != null) {
                            TextButton(onClick = onAddComment) { Text("回复") }
                        }
                    }
                }
                item {
                    InlineAsyncContent(state = state.comments, onRetry = viewModel::retryComments) { comments ->
                        if (comments.isEmpty()) {
                            EmptyBox("还没有评论。")
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                comments.forEach { comment ->
                                    CommentCard(
                                        comment = comment,
                                        onEdit = onEditComment
                                            ?.takeIf { currentUsername != null && comment.author?.username == currentUsername }
                                            ?.let { edit -> { edit(comment.id) } },
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    LoadMoreRow(
                        loading = state.loadingMoreComments,
                        hasMore = state.commentsHasMore,
                        error = state.loadMoreError,
                        onLoadMore = viewModel::loadMoreComments,
                    )
                }

                if (detail is WorkDetail.PullDetail) {
                    item { SectionHeading("文件变更") }
                    item {
                        InlineAsyncContent(state = state.files, onRetry = viewModel::retryFiles) { files ->
                            if (files.isEmpty()) {
                                EmptyBox("没有文件变更。")
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    files.forEach { FileCard(it) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IssueDetailHeader(issue: Issue, onEdit: (() -> Unit)?) {
    DetailCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusChip(issue.state)
                issue.priority?.takeIf { it.isNotBlank() }?.let { StatusChip(it) }
            }
            onEdit?.let { TextButton(onClick = it) { Text("编辑") } }
        }
        Text(
            issue.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
        )
        LabelFlow(issue.labels)
        Text(
            listOfNotNull(
                issue.author?.displayName,
                issue.createdAt?.take(10),
                issue.updatedAt?.take(10)?.let { "更新 $it" },
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (issue.assignees.isNotEmpty()) {
            Text(
                "负责人：${issue.assignees.joinToString { it.displayName }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        MarkdownContent(issue.body?.takeIf { it.isNotBlank() } ?: "这个 Issue 没有描述。")
    }
}

@Composable
private fun PullDetailHeader(pull: PullRequest) {
    DetailCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusChip(pull.state)
            pull.mergeableState?.takeIf { it.isNotBlank() }?.let { StatusChip(it) }
            if (pull.isWip) StatusChip("WIP")
        }
        Text(
            pull.title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                "${pull.head?.ref ?: "?"}  →  ${pull.base?.ref ?: "?"}",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = CnbMono,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            )
        }
        pull.blockedOn?.takeIf { it.isNotBlank() }?.let {
            Text("阻塞原因：$it", color = MaterialTheme.colorScheme.error)
        }
        LabelFlow(pull.labels)
        if (pull.reviewers.isNotEmpty()) {
            Text(
                "评审：${pull.reviewers.joinToString { "${it.user?.displayName ?: "?"} (${it.reviewState ?: "pending"})" }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Text(
            listOfNotNull(
                pull.author?.displayName,
                pull.createdAt?.take(10),
                "评论 ${pull.commentCount}",
                "评审 ${pull.reviewCount}",
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SelectionContainer {
            MarkdownContent(pull.body?.takeIf { it.isNotBlank() } ?: "这个 Pull request 没有描述。")
        }
    }
}

@Composable
private fun CommentCard(comment: IssueComment, onEdit: (() -> Unit)?) {
    DetailCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                comment.author?.displayName ?: "未知用户",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            onEdit?.let { TextButton(onClick = it) { Text("编辑") } }
        }
        Text(
            comment.createdAt?.take(10) ?: "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MarkdownContent(comment.body)
    }
}

@Composable
private fun FileCard(file: PullFile) {
    DetailCard {
        Text(
            file.filename,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = CnbMono,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusChip(file.status)
            Text("+${file.additions}", color = MaterialTheme.colorScheme.primary)
            Text("-${file.deletions}", color = MaterialTheme.colorScheme.error)
        }
        file.patch?.takeIf { it.isNotBlank() }?.let { patch ->
            SelectionContainer {
                Text(
                    patch,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = CnbMono,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                )
            }
        }
    }
}
