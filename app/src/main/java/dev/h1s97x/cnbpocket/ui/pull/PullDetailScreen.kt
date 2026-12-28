package dev.h1s97x.cnbpocket.ui.pull

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.IssueDraftStore
import dev.h1s97x.cnbpocket.core.store.PullViewedStore
import dev.h1s97x.cnbpocket.core.model.CommitStatus
import dev.h1s97x.cnbpocket.core.model.IssueComment
import dev.h1s97x.cnbpocket.core.model.PullCommit
import dev.h1s97x.cnbpocket.core.model.PullFile
import dev.h1s97x.cnbpocket.core.model.PullRequest
import dev.h1s97x.cnbpocket.core.model.PullReview
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.DetailCard
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.InlineAsyncContent
import dev.h1s97x.cnbpocket.ui.components.LabelFlow
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.MarkdownContent
import dev.h1s97x.cnbpocket.ui.components.SectionHeading
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.components.TopBarTitle
import dev.h1s97x.cnbpocket.ui.components.UncertainBanner
import dev.h1s97x.cnbpocket.ui.components.resolveMarkdownLink
import dev.h1s97x.cnbpocket.ui.theme.CnbMono
import kotlinx.coroutines.launch

private const val INITIAL_HUNKS = 3
private const val HUNK_STEP = 5
private const val MAX_LINES_PER_HUNK = 400

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullDetailScreen(
    session: CnbSession,
    repoPath: String,
    number: String,
    repositories: RepoRepository,
    auth: AuthRepository,
    drafts: IssueDraftStore,
    viewedStore: PullViewedStore,
    onBack: () -> Unit,
    viewModel: PullDetailViewModel = viewModel(factory = viewModelFactory {
        initializer {
            PullDetailViewModel(session, repoPath, number, repositories, auth, drafts, viewedStore)
        }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showReview by remember { mutableStateOf(false) }
    var showMerge by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { TopBarTitle("#$number · Pull request", repoPath) },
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
            state = state.pull,
            modifier = Modifier.padding(padding),
            onRetry = viewModel::refresh,
        ) { pull ->
            Column(Modifier.fillMaxSize()) {
                PrimaryTabRow(selectedTabIndex = state.tab.ordinal) {
                    PullTab.entries.forEach { tab ->
                        Tab(
                            selected = state.tab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            text = { Text(tab.label) },
                        )
                    }
                }
                state.refreshError?.let { error ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            "刷新失败，保留上次内容：$error",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = viewModel::refresh) { Text("重试") }
                    }
                }
                when (state.tab) {
                    PullTab.OVERVIEW -> OverviewTab(
                        pull = pull,
                        state = state,
                        onOpenReview = { showReview = true },
                        onOpenMerge = { showMerge = true },
                        onRetry = viewModel::retryCurrentTab,
                    )
                    PullTab.DISCUSSION -> DiscussionTab(state, viewModel)
                    PullTab.COMMITS -> CommitsTab(state, viewModel::retryCurrentTab)
                    PullTab.FILES -> FilesTab(state, viewModel)
                    PullTab.CHECKS -> ChecksTab(state, viewModel::retryCurrentTab)
                }
            }

            if (showReview) {
                ReviewDialog(
                    state = state,
                    onBodyChange = viewModel::onReviewBodyChange,
                    onSubmit = viewModel::submitReview,
                    onRetry = viewModel::retryReviewAfterCheck,
                    onDismiss = { showReview = false },
                )
            }
            if (showMerge) {
                MergeDialog(
                    pull = pull,
                    state = state,
                    onConfirm = viewModel::merge,
                    onRetry = viewModel::retryMergeAfterCheck,
                    onDismiss = { showMerge = false },
                )
            }
        }
    }
}

@Composable
private fun OverviewTab(
    pull: PullRequest,
    state: PullDetailUiState,
    onOpenReview: () -> Unit,
    onOpenMerge: () -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { PullHeader(pull) }
        item {
            DetailCard {
                val blocked = blockedReason(pull)
                when {
                    pull.isMerged -> Text(
                        "已合并${pull.mergedBy?.displayName?.let { "，由 $it 操作" }.orEmpty()}。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    pull.state != "open" -> Text(
                        "这个 Pull request 已关闭。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    else -> {
                        blocked?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenMerge,
                                enabled = blocked == null && !state.mergeSubmitting,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            ) {
                                Text(if (state.mergeSubmitting) "合并中…" else "合并…")
                            }
                            Button(
                                onClick = onOpenReview,
                                enabled = !state.reviewSubmitting,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            ) {
                                Text(if (state.reviewSubmitting) "提交中…" else "评审…")
                            }
                        }
                    }
                }
                if (pull.isForceMerged) {
                    Text(
                        "这次合并绕过了分支保护规则。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        item { SectionHeading("评审记录") }
        item {
            InlineAsyncContent(state = state.reviews, onRetry = onRetry) { reviews ->
                if (reviews.isEmpty()) {
                    EmptyBox("还没有评审。")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        reviews.forEach { ReviewCard(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PullHeader(pull: PullRequest) {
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
        LabelFlow(pull.labels)
        if (pull.reviewers.isNotEmpty()) {
            Text(
                "评审人：${pull.reviewers.joinToString { "${it.user?.displayName ?: "?"}（${it.reviewState ?: "pending"}）" }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (pull.assignees.isNotEmpty()) {
            Text(
                "处理人：${pull.assignees.joinToString { it.displayName }}",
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
        MarkdownContent(pull.body?.takeIf { it.isNotBlank() } ?: "这个 Pull request 没有描述。")
    }
}

@Composable
private fun ReviewCard(review: PullReview) {
    DetailCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                review.author?.displayName ?: "未知用户",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            review.state?.takeIf { it.isNotBlank() }?.let { StatusChip(it) }
        }
        review.createdAt?.take(10)?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        review.body?.takeIf { it.isNotBlank() }?.let { MarkdownContent(it) }
    }
}

@Composable
private fun DiscussionTab(state: PullDetailUiState, viewModel: PullDetailViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SectionHeading("评论") }
        item {
            InlineAsyncContent(state = state.comments, onRetry = viewModel::retryComments) { comments ->
                if (comments.isEmpty()) {
                    EmptyBox("还没有评论。")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        comments.forEach { CommentCard(it) }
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
        item {
            DetailCard {
                OutlinedTextField(
                    value = state.commentBody,
                    onValueChange = viewModel::onCommentChange,
                    label = { Text("评论（支持 Markdown）") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                )
                state.commentError?.takeIf { !state.commentUncertain }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
                if (state.commentUncertain) {
                    UncertainBanner(state.commentError, viewModel::retryCommentAfterCheck)
                }
                Button(
                    onClick = viewModel::submitComment,
                    enabled = !state.commentSubmitting && !state.commentUncertain,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                ) {
                    Text(if (state.commentSubmitting) "发送中…" else "发送评论")
                }
            }
        }
    }
}

@Composable
private fun CommentCard(comment: IssueComment) {
    DetailCard {
        Text(
            comment.author?.displayName ?: "未知用户",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
        )
        comment.createdAt?.take(10)?.let {
            Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        MarkdownContent(comment.body)
    }
}

@Composable
private fun CommitsTab(state: PullDetailUiState, onRetry: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            InlineAsyncContent(state = state.commits, onRetry = onRetry) { commits ->
                if (commits.isEmpty()) {
                    EmptyBox("没有提交。")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        commits.forEach { CommitCard(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommitCard(commit: PullCommit) {
    DetailCard {
        Text(
            commit.sha.take(7),
            style = MaterialTheme.typography.labelMedium,
            fontFamily = CnbMono,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            commit.commit?.message?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "（没有提交说明）",
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            listOfNotNull(
                commit.author?.displayName ?: commit.commit?.author?.name,
                commit.commit?.author?.date?.take(10),
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FilesTab(state: PullDetailUiState, viewModel: PullDetailViewModel) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var showIndex by remember { mutableStateOf(false) }
    InlineAsyncContent(state = state.files, onRetry = viewModel::retryCurrentTab) { files ->
        if (files.isEmpty()) {
            EmptyBox("没有文件变更。")
        } else {
            if (showIndex) {
                FileIndexDialog(
                    files = files,
                    viewed = state.viewed,
                    onDismiss = { showIndex = false },
                    onPick = { name ->
                        showIndex = false
                        val position = files.indexOfFirst { it.filename == name }
                        if (position >= 0) {
                            scope.launch { listState.animateScrollToItem(position + 1) }
                        }
                    },
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "files-header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "已阅 ${files.count { it.filename in state.viewed }} / ${files.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { showIndex = true }) { Text("文件索引") }
                    }
                }
                items(files, key = { it.filename }) { file ->
                    FileRow(
                        file = file,
                        expanded = state.expandedFile == file.filename,
                        viewed = file.filename in state.viewed,
                        onToggle = { viewModel.toggleFile(file.filename) },
                        onViewed = { viewModel.setViewed(file.filename, it) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FileIndexDialog(
    files: List<PullFile>,
    viewed: Set<String>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("文件索引 · ${files.size}") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(files, key = { it.filename }) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { onPick(file.filename) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            file.filename,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = CnbMono,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (file.filename in viewed) StatusChip("已阅")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        },
    )
}

@Composable
private fun FileRow(
    file: PullFile,
    expanded: Boolean,
    viewed: Boolean,
    onToggle: () -> Unit,
    onViewed: (Boolean) -> Unit,
) {
    DetailCard {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onToggle),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    file.filename,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = CnbMono,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusChip(file.status)
                    Text("+${file.additions}", color = MaterialTheme.colorScheme.primary)
                    Text("-${file.deletions}", color = MaterialTheme.colorScheme.error)
                }
            }
            Checkbox(checked = viewed, onCheckedChange = onViewed)
        }
        if (expanded) FileDiff(file.patch)
    }
}

@Composable
private fun FileDiff(patch: String?) {
    if (patch.isNullOrBlank()) {
        Text(
            "这个文件没有可显示的差异（可能是二进制文件或差异过大）。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val hunks = remember(patch) { parsePatch(patch) }
    var visible by remember(patch) { mutableIntStateOf(INITIAL_HUNKS) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        hunks.take(visible).forEach { HunkView(it) }
        if (visible < hunks.size) {
            TextButton(onClick = { visible += HUNK_STEP }) {
                Text("展开其余 ${hunks.size - visible} 个差异块")
            }
        }
    }
}

@Composable
private fun HunkView(hunk: DiffHunk) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.horizontalScroll(rememberScrollState()).padding(10.dp)) {
            Text(
                hunk.header,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CnbMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = false,
            )
            val shown = hunk.lines.take(MAX_LINES_PER_HUNK)
            shown.forEach { line ->
                Text(
                    line.text,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = CnbMono,
                    softWrap = false,
                    color = when (line.type) {
                        DiffLineType.ADD -> MaterialTheme.colorScheme.primary
                        DiffLineType.DELETE -> MaterialTheme.colorScheme.error
                        DiffLineType.CONTEXT -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
            if (hunk.lines.size > shown.size) {
                Text(
                    "… 这个块还有 ${hunk.lines.size - shown.size} 行没有显示",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ChecksTab(state: PullDetailUiState, onRetry: () -> Unit) {
    val browser = LocalUriHandler.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            InlineAsyncContent(state = state.statuses, onRetry = onRetry) { statuses ->
                if (statuses.statuses.isEmpty()) {
                    EmptyBox("没有状态检查。")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        statuses.state?.takeIf { it.isNotBlank() }?.let { StatusChip(it) }
                        statuses.statuses.forEach { status ->
                            StatusCard(status) { url -> browser.openUri(url) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(status: CommitStatus, onOpen: (String) -> Unit) {
    DetailCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                status.context,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            status.state?.takeIf { it.isNotBlank() }?.let { StatusChip(it) }
        }
        status.description?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium)
        }
        resolveMarkdownLink(status.targetUrl.orEmpty(), null)?.let { url ->
            TextButton(onClick = { onOpen(url) }) { Text("查看详情") }
        }
    }
}

@Composable
private fun ReviewDialog(
    state: PullDetailUiState,
    onBodyChange: (String) -> Unit,
    onSubmit: (ReviewEvent) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    var event by remember { mutableStateOf(ReviewEvent.APPROVE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("提交评审") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReviewEvent.entries.forEach { candidate ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = event == candidate,
                            role = Role.RadioButton,
                            onClick = { event = candidate },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = event == candidate, onClick = null)
                        Text(candidate.label)
                    }
                }
                OutlinedTextField(
                    value = state.reviewBody,
                    onValueChange = onBodyChange,
                    label = {
                        Text(if (event == ReviewEvent.APPROVE) "评审意见（可留空）" else "评审意见")
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
                )
                state.reviewError?.takeIf { !state.reviewUncertain }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
                if (state.reviewUncertain) UncertainBanner(state.reviewError, onRetry)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(event) },
                enabled = !state.reviewSubmitting && !state.reviewUncertain,
            ) {
                Text(if (state.reviewSubmitting) "提交中…" else "提交")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun MergeDialog(
    pull: PullRequest,
    state: PullDetailUiState,
    onConfirm: (MergeStyle) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    var style by remember { mutableStateOf(MergeStyle.MERGE) }
    val statuses = (state.statuses as? UiState.Ready)?.value
    val checks = when {
        statuses == null -> "检查状态还没读到。"
        statuses.statuses.isEmpty() -> "没有状态检查。"
        else -> "检查：${statuses.state ?: "未知"}（${statuses.statuses.size} 项）"
    }
    val reviews = if (pull.reviewers.isEmpty()) {
        "没有指定评审人。"
    } else {
        "评审：" + pull.reviewers.joinToString {
            "${it.user?.displayName ?: "?"}（${it.reviewState ?: "pending"}）"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("合并到 ${pull.base?.ref ?: "?"}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(checks, style = MaterialTheme.typography.bodyMedium)
                Text(reviews, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "合并后不能撤销。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                MergeStyle.entries.forEach { candidate ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = style == candidate,
                            role = Role.RadioButton,
                            onClick = { style = candidate },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = style == candidate, onClick = null)
                        Text(candidate.label)
                    }
                }
                state.mergeError?.takeIf { !state.mergeUncertain }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
                if (state.mergeUncertain) {
                    UncertainBanner(
                        error = state.mergeError,
                        onRetry = onRetry,
                        title = "结果未知：可能已经合并。",
                        actionLabel = "已核对，确认未合并，重发",
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(style) },
                enabled = !state.mergeSubmitting && !state.mergeUncertain,
            ) {
                Text(if (state.mergeSubmitting) "合并中…" else "确认合并")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
