package dev.h1s97x.cnbpocket.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.EventTargetKind
import dev.h1s97x.cnbpocket.data.model.RepoEvent
import dev.h1s97x.cnbpocket.data.model.target
import dev.h1s97x.cnbpocket.data.repo.ActivityRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.work.WorkType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(
    session: CnbSession,
    activity: ActivityRepository,
    username: String? = null,
    onOpenRepo: (String) -> Unit,
    onOpenWork: (String, WorkType, String) -> Unit,
    onOpenWatch: () -> Unit = {},
    refresh: Boolean = false,
    onRefreshConsumed: () -> Unit = {},
    viewModel: ActivityViewModel = viewModel(factory = viewModelFactory {
        initializer { ActivityViewModel(session, username, activity) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val allEntries = (state.entries as? UiState.Ready)?.value.orEmpty()
    val unreadCount = allEntries.count { !it.read }
    val visibleEntries = if (state.unreadOnly) allEntries.filter { !it.read } else allEntries
    val scanningLabel = when {
        state.scanning && state.scanTotal > 0 ->
            "已显示部分动态，正在扫描 ${state.scanDone}/${state.scanTotal}…"

        state.scanning -> "已显示部分动态，正在继续扫描…"
        state.entries is UiState.Loading && state.scanTotal > 0 ->
            "正在扫描仓库动态 ${state.scanDone}/${state.scanTotal}…"

        else -> null
    }

    LaunchedEffect(refresh) {
        if (refresh) {
            viewModel.refresh()
            onRefreshConsumed()
        }
    }

    DisposableEffect(viewModel) {
        viewModel.ensureLoaded()
        onDispose { viewModel.onScreenLeft() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "动态",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                },
                actions = {
                    TextButton(
                        onClick = viewModel::markAllRead,
                        enabled = unreadCount > 0,
                    ) {
                        Text("全部已读")
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxWidth(),
        ) {
            ActivitySummary(
                state = state,
                unreadCount = unreadCount,
                onOpenWatch = onOpenWatch,
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                RANGE_OPTIONS.forEachIndexed { index, hours ->
                    SegmentedButton(
                        selected = state.hours == hours,
                        onClick = { viewModel.selectHours(hours) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = RANGE_OPTIONS.size),
                    ) {
                        Text("$hours 小时")
                    }
                }
            }
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                SegmentedButton(
                    selected = !state.unreadOnly,
                    onClick = { if (state.unreadOnly) viewModel.toggleUnreadOnly() },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text("全部")
                }
                SegmentedButton(
                    selected = state.unreadOnly,
                    onClick = { if (!state.unreadOnly) viewModel.toggleUnreadOnly() },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text("未读 $unreadCount")
                }
            }

            state.refreshError?.let { error ->
                ActivityNotice(
                    text = "刷新失败，保留上次内容：$error",
                    isError = true,
                    actionLabel = "重试",
                    onAction = viewModel::refresh,
                )
            }
            if (state.candidateIncomplete) {
                val detail = when {
                    state.candidateOwnFailed && state.candidateStarredFailed ->
                        "自有和星标仓库都没读到"

                    state.candidateOwnFailed -> "自有仓库没读到"
                    state.candidateStarredFailed -> "星标仓库没读到"
                    else -> "仓库数量太多，只取了前 ${state.candidateCount} 个"
                }
                ActivityNotice(
                    text = "候选仓库列表未完整加载（$detail），动态可能缺少部分仓库。",
                    isError = false,
                    actionLabel = if (state.candidateTruncated && !state.candidateOwnFailed && !state.candidateStarredFailed) {
                        "调整关注范围"
                    } else {
                        "重试"
                    },
                    onAction = if (state.candidateTruncated && !state.candidateOwnFailed && !state.candidateStarredFailed) {
                        onOpenWatch
                    } else {
                        viewModel::refresh
                    },
                )
            }
            if (state.watchedTruncated) {
                ActivityNotice(
                    text = "关注的仓库超过单次扫描上限，只扫描了前 ${state.scannedRepoCount} 个。",
                    isError = false,
                    actionLabel = "调整关注范围",
                    onAction = onOpenWatch,
                )
            }
            if (scanningLabel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp).semantics { contentDescription = "加载中" },
                        strokeWidth = 2.dp,
                    )
                    Text(
                        scanningLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AsyncContent(
                state = state.entries,
                onRetry = viewModel::refresh,
            ) {
                if (visibleEntries.isEmpty()) {
                    EmptyBox(
                        if (state.unreadOnly) "最近 ${state.hours} 小时没有未读动态。"
                        else "最近 ${state.hours} 小时没有仓库动态。",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(visibleEntries, key = { it.event.key }) { entry ->
                            EventCard(
                                entry = entry,
                                onClick = {
                                    val event = entry.event
                                    viewModel.markRead(event)
                                    when (val target = event.target()) {
                                        null -> Unit
                                        else -> when (target.kind) {
                                            EventTargetKind.ISSUE -> target.number?.let {
                                                onOpenWork(target.repoPath, WorkType.ISSUE, it)
                                            }

                                            EventTargetKind.PULL -> target.number?.let {
                                                onOpenWork(target.repoPath, WorkType.PULL, it)
                                            }

                                            EventTargetKind.REPO -> onOpenRepo(target.repoPath)
                                        }
                                    }
                                },
                            )
                        }
                        item {
                            EarlierRow(state = state, onLoadEarlier = viewModel::loadEarlier)
                        }
                    }
                }
            }
        }
    }
}

private val RANGE_OPTIONS = listOf(1, 6, 24)

@Composable
private fun ActivityNotice(
    text: String,
    isError: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun EarlierRow(state: ActivityUiState, onLoadEarlier: () -> Unit) {
    when {
        state.loadingEarlier -> Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp).semantics { contentDescription = "加载中" },
                strokeWidth = 2.dp,
            )
            Text("加载中…", modifier = Modifier.padding(start = 8.dp))
        }

        state.earlierError != null -> TextButton(onClick = onLoadEarlier, modifier = Modifier.fillMaxWidth()) {
            Text("加载更早失败：${state.earlierError}，点此重试")
        }

        state.hours < MAX_HOURS -> TextButton(onClick = onLoadEarlier, modifier = Modifier.fillMaxWidth()) {
            Text("加载更早 $HOUR_STEP 小时")
        }

        else -> Text(
            "已经到 $MAX_HOURS 小时上限。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun ActivitySummary(
    state: ActivityUiState,
    unreadCount: Int,
    onOpenWatch: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "最近 ${state.hours} 小时 · $unreadCount 条未读",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                if (state.watchConfigured) {
                    "扫描你关注的 ${state.scannedRepoCount} 个仓库"
                } else {
                    "扫描我参与的和星标的 ${state.scannedRepoCount} 个仓库（还没设置关注范围）"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.rangeLabel.isNotBlank()) {
                Text(
                    "范围 ${state.rangeLabel} · 更新于 ${state.updatedAt.displayClock()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.failedRepos.isNotEmpty()) {
                Text(
                    "${state.failedRepos.size} 个仓库读取失败：${state.failedRepos.take(3).joinToString("、")}" +
                        if (state.failedRepos.size > 3) " 等" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            TextButton(onClick = onOpenWatch) { Text("设置关注范围") }
        }
    }
}

@Composable
private fun EventCard(entry: ActivityEntry, onClick: () -> Unit) {
    val event = entry.event
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!entry.read) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(999.dp)),
                    )
                }
                Text(
                    event.headline(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    event.createdAt.displayTime(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text(
                event.primaryTitle(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            event.primaryDetail()?.let { detail ->
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    event.repo.path,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                event.stateLabel()?.let { StatusChip(it) }
            }
        }
    }
}

private fun RepoEvent.headline(): String {
    val actor = actor.displayName.ifBlank { "有人" }
    return when (type) {
        "IssueEvent" -> "$actor ${action.issueAction()} Issue"
        "IssueCommentEvent" -> "$actor 评论了 Issue"
        "PullRequestEvent" -> "$actor ${action.pullAction()} Pull request"
        "PullRequestReviewEvent" -> "$actor 提交了 PR 评审"
        "PullRequestReviewCommentEvent" -> "$actor 发表了评审评论"
        "PushEvent" -> "$actor 推送了 ${distinctSize ?: commits.size} 个提交"
        "ReleaseEvent" -> "$actor 发布了版本"
        "WatchEvent" -> "$actor Star 了仓库"
        "ForkEvent" -> "$actor Fork 了仓库"
        "CreateEvent" -> "$actor 创建了${refType.displayResource()}"
        "DeleteEvent" -> "$actor 删除了${refType.displayResource()}"
        "MemberEvent" -> "$actor 添加了仓库成员"
        "PublicEvent" -> "$actor 将仓库设为公开"
        else -> "$actor 更新了仓库"
    }
}

private fun RepoEvent.primaryTitle(): String = when (type) {
    "IssueEvent", "IssueCommentEvent" -> issue?.title ?: "Issue #${number ?: "—"}"
    "PullRequestEvent", "PullRequestReviewEvent", "PullRequestReviewCommentEvent" ->
        pullRequest?.title ?: "Pull request #${number ?: "—"}"

    "PushEvent" -> commits.firstOrNull()?.message?.lineSequence()?.firstOrNull()
        ?: ref?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: repo.path

    "ReleaseEvent" -> release?.name?.takeIf { it.isNotBlank() } ?: release?.tagName ?: "新版本"
    "CreateEvent", "DeleteEvent" -> ref.orEmpty()
    else -> repo.path
}

private fun RepoEvent.primaryDetail(): String? = when (type) {
    "IssueEvent", "IssueCommentEvent" -> comment?.body ?: issue?.body
    "PullRequestEvent", "PullRequestReviewEvent" -> pullRequest?.body
    "PullRequestReviewCommentEvent" -> comment?.body ?: pullRequest?.body
    "PushEvent" -> commits.take(3).joinToString("\n") { "• ${it.message.lineSequence().first()}" }
    "ReleaseEvent" -> release?.body
    else -> null
}?.trim()?.takeIf { it.isNotEmpty() }?.take(280)

private fun RepoEvent.stateLabel(): String? = when (type) {
    "IssueEvent", "IssueCommentEvent" -> issue?.state?.takeIf { it.isNotBlank() }
    "PullRequestEvent", "PullRequestReviewEvent", "PullRequestReviewCommentEvent" ->
        pullRequest?.state?.takeIf { it.isNotBlank() }

    else -> null
}

private fun String?.issueAction(): String = when (this) {
    "opened" -> "创建了"
    "closed" -> "关闭了"
    "reopened" -> "重新打开了"
    "edited" -> "更新了"
    "assigned" -> "分配了"
    "unassigned" -> "取消了"
    "labeled" -> "标记了"
    "unlabeled" -> "移除了标记"
    else -> "更新了"
}

private fun String?.pullAction(): String = when (this) {
    "opened" -> "创建了"
    "closed" -> "关闭了"
    "reopened" -> "重新打开了"
    "edited" -> "更新了"
    else -> "更新了"
}

private fun String?.displayResource(): String = when (this) {
    "branch" -> "分支"
    "tag" -> "标签"
    "repository" -> "仓库"
    else -> "资源"
}

private fun Long.displayClock(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

private fun String?.displayTime(): String {
    if (isNullOrBlank()) return ""
    return runCatching {
        Instant.parse(this)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
    }.getOrDefault(this)
}
