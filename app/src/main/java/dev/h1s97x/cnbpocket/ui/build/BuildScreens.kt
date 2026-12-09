package dev.h1s97x.cnbpocket.ui.build

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import dev.h1s97x.cnbpocket.data.model.BuildRecord
import dev.h1s97x.cnbpocket.data.model.PipelineStatus
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.DetailCard
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.InlineAsyncContent
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.SectionHeading
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.components.formatDuration
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildListScreen(
    session: CnbSession,
    repoPath: String,
    repositories: RepoRepository,
    onBack: () -> Unit,
    onOpenBuild: (String) -> Unit,
    viewModel: BuildListViewModel = viewModel(factory = viewModelFactory {
        initializer { BuildListViewModel(session, repoPath, repositories) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "构建历史",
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
            state = state.records,
            modifier = Modifier.padding(padding),
            onRetry = viewModel::refresh,
        ) { records ->
            if (records.isEmpty()) {
                EmptyBox("还没有构建记录。")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(records, key = { it.sn }) { record ->
                        BuildRecordCard(record = record, onClick = { onOpenBuild(record.sn) })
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

@Composable
private fun BuildRecordCard(
    record: BuildRecord,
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusChip(record.status)
                Text(
                    "#${record.sn}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = CnbMono,
                )
            }
            Text(
                record.title.ifBlank { record.sha?.take(7) ?: "构建 #${record.sn}" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(
                    record.sourceRef,
                    record.targetRef,
                    record.event,
                    record.createTime?.replace('T', ' ')?.take(16),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val failure = if (record.pipelineFailCount > 0) " · ${record.pipelineFailCount} 失败" else ""
            Text(
                "流水线 ${record.pipelineSuccessCount}/${record.pipelineTotalCount} 成功" +
                    "$failure · ${formatDuration(record.duration)}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildDetailScreen(
    session: CnbSession,
    repoPath: String,
    sn: String,
    repositories: RepoRepository,
    onBack: () -> Unit,
    viewModel: BuildDetailViewModel = viewModel(factory = viewModelFactory {
        initializer { BuildDetailViewModel(session, repoPath, sn, repositories) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "构建 #$sn",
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
            state = state.build,
            modifier = Modifier.padding(padding),
            onRetry = viewModel::refresh,
        ) { build ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    DetailCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusChip(build.status)
                            Text(
                                "${build.pipelinesStatus.size} 条流水线",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Text(
                            "点击阶段查看日志。状态为 pending / start 时可手动刷新。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (build.pipelinesStatus.isEmpty()) {
                    item { EmptyBox("这次构建还没有流水线状态。") }
                }

                build.pipelinesStatus.forEach { (key, pipeline) ->
                    item { SectionHeading(pipeline.name.ifBlank { key }) }
                    item {
                        PipelineCard(
                            pipeline = pipeline,
                            selectedStageId = state.selectedStage?.id,
                            onSelectStage = { stage ->
                                viewModel.selectStage(pipeline.id.ifBlank { key }, stage)
                            },
                        )
                    }
                }

                state.selectedStage?.let { stage ->
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionHeading("日志 · ${stage.name}")
                            TextButton(onClick = viewModel::clearStage) { Text("收起") }
                        }
                    }
                    item {
                        state.stageLog?.let { logState ->
                            InlineAsyncContent(state = logState, onRetry = {
                                state.selectedPipelineId?.let { pipelineId ->
                                    viewModel.selectStage(pipelineId, stage)
                                }
                            }) { log ->
                                DetailCard {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        StatusChip(log.status)
                                        Text(formatDuration(log.duration))
                                    }
                                    log.error?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, color = MaterialTheme.colorScheme.error)
                                    }
                                    if (log.content.isEmpty()) {
                                        Text(
                                            "这个阶段没有日志输出。",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        SelectionContainer {
                                            Text(
                                                log.content.joinToString("\n"),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = CnbMono,
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            )
                                        }
                                    }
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
private fun PipelineCard(
    pipeline: PipelineStatus,
    selectedStageId: String?,
    onSelectStage: (dev.h1s97x.cnbpocket.data.model.Stage) -> Unit,
) {
    DetailCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusChip(pipeline.status)
            Text(formatDuration(pipeline.duration), style = MaterialTheme.typography.bodySmall)
        }
        if (pipeline.stages.isEmpty()) {
            Text("没有阶段信息。", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            pipeline.stages.forEach { stage ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (stage.id == selectedStageId) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    modifier = Modifier.fillMaxWidth().clickable { onSelectStage(stage) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stage.name, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                formatDuration(stage.duration),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusChip(stage.status)
                    }
                }
            }
        }
    }
}
