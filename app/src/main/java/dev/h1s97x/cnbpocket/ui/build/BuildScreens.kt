package dev.h1s97x.cnbpocket.ui.build

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.BuildRecord
import dev.h1s97x.cnbpocket.data.model.BuildStageResult
import dev.h1s97x.cnbpocket.data.model.BuildStatusResult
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
import kotlinx.coroutines.launch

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
                record.title.ifBlank { record.commitTitle ?: record.sha?.take(7) ?: "构建 #${record.sn}" },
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
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val listState = rememberLazyListState()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onForeground()
                Lifecycle.Event.ON_STOP -> viewModel.onBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.selectedStage?.id) {
        if (state.selectedStage == null) return@LaunchedEffect
        val target = listState.layoutInfo.totalItemsCount
        if (target > 0) runCatching { listState.animateScrollToItem(target) }
    }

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
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    BuildHeaderCard(
                        build = build,
                        record = state.record,
                        repoPath = repoPath,
                        polling = state.polling,
                        pollNote = state.pollNote,
                        onLocateFailure = {
                            if (!viewModel.locateFailure()) {
                                Toast.makeText(context, "这次构建没有失败阶段。", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onOpenUrl = { runCatching { browser.openUri(it) } },
                    )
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
                                StageLogView(
                                    log = log,
                                    query = state.logQuery,
                                    onQueryChange = viewModel::onLogQueryChange,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildHeaderCard(
    build: BuildStatusResult,
    record: BuildRecord?,
    repoPath: String,
    polling: Boolean,
    pollNote: String?,
    onLocateFailure: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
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
            if (polling) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text("跟踪中", style = MaterialTheme.typography.labelSmall)
            }
        }
        Text(
            "点阶段看日志。构建运行中只在前台自动跟踪，退到后台即停止。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        record?.let { InfoLine("分支", branchLabel(it)) }
        record?.sha?.takeIf { it.isNotBlank() }?.let { sha ->
            InfoLine("提交", listOfNotNull(sha.take(7), record.commitTitle).joinToString(" "))
        }
        record?.let { InfoLine("触发", triggerLabel(it)) }
        record?.sourceSlug?.takeIf { it.isNotBlank() && it != repoPath }?.let {
            InfoLine("源仓库", it)
        }
        pollNote?.takeIf { it.isNotBlank() }?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onLocateFailure) { Text("定位失败阶段") }
            record?.buildLogUrl?.takeIf { it.isNotBlank() }?.let { url ->
                TextButton(onClick = { onOpenUrl(url) }) { Text("网页日志") }
            }
            record?.eventUrl?.takeIf { it.isNotBlank() }?.let { url ->
                TextButton(onClick = { onOpenUrl(url) }) { Text("触发来源") }
            }
        }
    }
}

private fun branchLabel(record: BuildRecord): String {
    val source = record.sourceRef?.takeIf { it.isNotBlank() } ?: return "—"
    val target = record.targetRef?.takeIf { it.isNotBlank() && it != source }
    return if (target == null) source else "$source → $target"
}

private fun triggerLabel(record: BuildRecord): String =
    listOfNotNull(
        record.event?.takeIf { it.isNotBlank() },
        record.nickName?.takeIf { it.isNotBlank() } ?: record.userName?.takeIf { it.isNotBlank() },
        record.createTime?.replace('T', ' ')?.take(16),
    ).joinToString(" · ").ifBlank { "—" }

@Composable
private fun InfoLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(52.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = CnbMono,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StageLogView(
    log: BuildStageResult,
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val horizontal = rememberScrollState()
    val lines = remember(log.content, query) {
        log.content.mapIndexedNotNull { index, line ->
            if (query.isBlank() || line.contains(query, ignoreCase = true)) index + 1 to line else null
        }
    }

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
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            label = { Text("搜索日志") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "清空搜索")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "匹配 ${lines.size} / 共 ${log.content.size} 行",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    copyToClipboard(context, lines.joinToString("\n") { it.second })
                    Toast.makeText(context, "已复制 ${lines.size} 行。", Toast.LENGTH_SHORT).show()
                },
                enabled = lines.isNotEmpty(),
            ) {
                Text(if (query.isBlank()) "复制全部" else "复制匹配行")
            }
            TextButton(
                onClick = { scope.launch { listState.animateScrollToItem(lines.lastIndex.coerceAtLeast(0)) } },
                enabled = lines.isNotEmpty(),
            ) {
                Text("跳到末尾")
            }
        }
        when {
            log.content.isEmpty() -> Text(
                "这个阶段没有日志输出。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            lines.isEmpty() -> Text(
                "没有匹配「$query」的行。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().heightIn(max = LOG_MAX_HEIGHT),
            ) {
                items(lines, key = { it.first }) { (number, line) ->
                    Row {
                        Text(
                            number.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = CnbMono,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(44.dp).padding(end = 8.dp),
                        )
                        Text(
                            line,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = CnbMono,
                            softWrap = false,
                            maxLines = 1,
                            modifier = Modifier.horizontalScroll(horizontal),
                        )
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("CNB 构建日志", text))
}

private val LOG_MAX_HEIGHT = 420.dp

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
