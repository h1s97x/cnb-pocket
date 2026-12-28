package dev.h1s97x.cnbpocket.ui.work

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.h1s97x.cnbpocket.core.model.Issue
import dev.h1s97x.cnbpocket.core.model.PullRequest
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.LabelFlow
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

@Composable
fun WorkListContent(
    type: WorkType,
    viewModel: WorkListViewModel,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier,
    onCreateIssue: (() -> Unit)? = null,
    refresh: Boolean = false,
    onRefreshConsumed: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filters = if (type == WorkType.ISSUE) {
        listOf(WorkFilter.OPEN, WorkFilter.CLOSED)
    } else {
        WorkFilter.entries
    }

    LaunchedEffect(refresh) {
        if (refresh) {
            viewModel.refresh()
            onRefreshConsumed()
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) {
                filters.forEachIndexed { index, filter ->
                    SegmentedButton(
                        selected = state.filter == filter,
                        onClick = { viewModel.selectFilter(filter) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = filters.size),
                    ) {
                        Text(filter.label)
                    }
                }
            }

            if (state.refreshError != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "刷新失败，保留上次内容：${state.refreshError}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::refresh) { Text("重试") }
                }
            }

            AsyncContent(
                state = state.entries,
                modifier = Modifier.weight(1f),
                onRetry = viewModel::refresh,
            ) { entries ->
                if (entries.isEmpty()) {
                    EmptyBox("这里还没有${type.label}。")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = if (type == WorkType.ISSUE && onCreateIssue != null) 88.dp else 16.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(entries, key = { it.number }) { entry ->
                            WorkListItem(
                                entry = entry,
                                onClick = { onOpenDetail(entry.number) },
                            )
                        }
                        item {
                            LoadMoreRow(
                                loading = state.loadingMore,
                                hasMore = state.hasMore,
                                error = state.loadMoreError,
                                onLoadMore = viewModel::loadMore,
                            )
                        }
                    }
                }
            }
        }
        if (type == WorkType.ISSUE && onCreateIssue != null) {
            FloatingActionButton(
                onClick = onCreateIssue,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) {
                Icon(Icons.Default.Add, contentDescription = "新建 Issue")
            }
        }
    }
}

@Composable
private fun WorkListItem(
    entry: WorkEntry,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (entry) {
                is WorkEntry.IssueEntry -> IssueRow(entry.issue)
                is WorkEntry.PullEntry -> PullRow(entry.pull)
            }
        }
    }
}

@Composable
private fun IssueRow(issue: Issue) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusChip("#${issue.number} · ${issue.state}")
        issue.priority?.takeIf { it.isNotBlank() }?.let { StatusChip(it) }
    }
    Text(
        issue.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    LabelFlow(issue.labels)
    Text(
        listOfNotNull(
            issue.author?.displayName,
            issue.updatedAt?.take(10),
            "评论 ${issue.commentCount}",
        ).joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PullRow(pull: PullRequest) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusChip("#${pull.number} · ${pull.state}")
        pull.mergeableState?.takeIf { it.isNotBlank() }?.let { StatusChip(it) }
    }
    Text(
        pull.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Text(
        "${pull.head?.ref ?: "?"} → ${pull.base?.ref ?: "?"}",
        style = MaterialTheme.typography.bodySmall,
        fontFamily = CnbMono,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    LabelFlow(pull.labels)
    Text(
        listOfNotNull(
            pull.author?.displayName,
            pull.updatedAt?.take(10),
            "评论 ${pull.commentCount}",
        ).joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
