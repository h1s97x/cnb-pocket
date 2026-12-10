package dev.h1s97x.cnbpocket.ui.work

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.Issue
import dev.h1s97x.cnbpocket.data.model.PullRequest
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.LabelFlow
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkListScreen(
    session: CnbSession,
    repoPath: String,
    type: WorkType,
    repositories: RepoRepository,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onCreateIssue: (() -> Unit)? = null,
    refresh: Boolean = false,
    onRefreshConsumed: () -> Unit = {},
    viewModel: WorkListViewModel = viewModel(factory = viewModelFactory {
        initializer { WorkListViewModel(session, repoPath, type, repositories) }
    }),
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            type.label,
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
            )
        },
        floatingActionButton = {
            if (type == WorkType.ISSUE && onCreateIssue != null) {
                FloatingActionButton(onClick = onCreateIssue) {
                    Icon(Icons.Default.Add, contentDescription = "新建 Issue")
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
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
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(entries, key = { "${it.number}:${it.title}" }) { entry ->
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
    }
}

@Composable
private fun WorkListItem(
    entry: WorkEntry,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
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
        fontWeight = FontWeight.ExtraBold,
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
        fontWeight = FontWeight.ExtraBold,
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
