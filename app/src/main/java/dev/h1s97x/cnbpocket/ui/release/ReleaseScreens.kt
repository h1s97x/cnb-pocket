package dev.h1s97x.cnbpocket.ui.release

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import dev.h1s97x.cnbpocket.core.model.DownloadStatus
import dev.h1s97x.cnbpocket.core.model.DownloadTask
import dev.h1s97x.cnbpocket.core.model.Release
import dev.h1s97x.cnbpocket.core.model.ReleaseAsset
import dev.h1s97x.cnbpocket.data.repo.DownloadManager
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.DetailCard
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.MarkdownContent
import dev.h1s97x.cnbpocket.ui.components.SectionHeading
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.components.TopBarTitle
import dev.h1s97x.cnbpocket.ui.download.DownloadActions
import dev.h1s97x.cnbpocket.ui.download.DownloadProgress
import dev.h1s97x.cnbpocket.ui.download.DownloadRemovalDialog
import dev.h1s97x.cnbpocket.ui.download.openDownload
import dev.h1s97x.cnbpocket.ui.download.rememberExporter
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseListScreen(
    session: CnbSession,
    repoPath: String,
    repositories: RepoRepository,
    onBack: () -> Unit,
    onOpenRelease: (String) -> Unit,
    onOpenLatestRelease: (() -> Unit)? = null,
    viewModel: ReleaseListViewModel = viewModel(factory = viewModelFactory {
        initializer { ReleaseListViewModel(session, repoPath, repositories) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { TopBarTitle("Releases", repoPath) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (onOpenLatestRelease != null) {
                        androidx.compose.material3.TextButton(onClick = onOpenLatestRelease) { Text("最新") }
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            state.refreshError?.let { error ->
                RefreshErrorNotice(error = error, onRetry = viewModel::refresh)
            }
            AsyncContent(
                state = state.releases,
                modifier = Modifier.weight(1f),
                onRetry = viewModel::refresh,
            ) { releases ->
                if (releases.isEmpty()) {
                    EmptyBox("这个仓库还没有 Release。")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(releases, key = { it.id }) { release ->
                            ReleaseCard(release = release, onClick = { onOpenRelease(release.id) })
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
private fun RefreshErrorNotice(error: String, onRetry: () -> Unit) {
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
        TextButton(onClick = onRetry) { Text("重试") }
    }
}

@Composable
private fun ReleaseCard(release: Release, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (release.isLatest) StatusChip("Latest")
                if (release.prerelease) StatusChip("Pre-release")
                if (release.draft) StatusChip("Draft")
            }
            Text(
                release.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                release.tagName,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = CnbMono,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                listOfNotNull(
                    release.author?.displayName?.takeIf { it.isNotBlank() },
                    release.publishedAt?.replace('T', ' ')?.take(16),
                    "${release.assets.size} 个附件",
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            release.body?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it.lineSequence().firstOrNull().orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseDetailScreen(
    session: CnbSession,
    repoPath: String,
    releaseId: String,
    repositories: RepoRepository,
    downloads: DownloadManager,
    username: String?,
    onBack: () -> Unit,
    viewModel: ReleaseDetailViewModel = viewModel(factory = viewModelFactory {
        initializer { ReleaseDetailViewModel(session, repoPath, releaseId, repositories) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val tasks by downloads.tasks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val browser = LocalUriHandler.current
    val export = rememberExporter()
    var pendingRemoval by remember(session, username) { mutableStateOf<List<DownloadTask>?>(null) }
    pendingRemoval?.let { selected ->
        DownloadRemovalDialog(session, downloads, selected, onDismiss = { pendingRemoval = null })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { TopBarTitle("Release", repoPath) },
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
        Column(modifier = Modifier.padding(padding)) {
            state.refreshError?.let { error ->
                RefreshErrorNotice(error = error, onRetry = viewModel::refresh)
            }
            AsyncContent(
                state = state.release,
                modifier = Modifier.weight(1f),
                onRetry = viewModel::refresh,
            ) { release ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        DetailCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (release.isLatest) StatusChip("Latest")
                                if (release.prerelease) StatusChip("Pre-release")
                                if (release.draft) StatusChip("Draft")
                            }
                            Text(
                                release.displayName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                release.tagName,
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = CnbMono,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                listOfNotNull(
                                    release.author?.displayName?.takeIf { it.isNotBlank() },
                                    release.publishedAt?.replace('T', ' ')?.take(16),
                                ).joinToString(" · ").ifBlank { "发布时间未知" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            release.body?.takeIf { it.isNotBlank() }?.let {
                                MarkdownContent(markdown = it)
                            }
                        }
                    }

                    item { SectionHeading("附件 · ${release.assets.size}") }
                    if (username.isNullOrBlank()) {
                        item {
                            Text(
                                "无法确认当前账号，下载已停用。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    if (release.assets.isEmpty()) {
                        item { EmptyBox("这个 Release 没有附件。") }
                    }
                    items(release.assets, key = { it.id.ifBlank { it.name } }) { asset ->
                        val task = tasks.firstOrNull {
                            it.hostId == session.host.id &&
                                it.username == username &&
                                it.repoPath == repoPath &&
                                it.releaseId == releaseId &&
                                it.assetId == asset.id.ifBlank { asset.name }
                        }
                        ReleaseAssetCard(
                            asset = asset,
                            task = task,
                            canDownload = !username.isNullOrBlank(),
                            onDownload = { username?.let { downloads.start(session, it, repoPath, releaseId, asset) } },
                            onCancel = { task?.let { downloads.cancel(it.id) } },
                            onRetry = { task?.let { downloads.retry(session, it.id) } },
                            onOpen = {
                                task?.let { current ->
                                    downloads.uriFor(current)?.let { openDownload(context, it, asset.mimeType) }
                                }
                            },
                            onExport = { task?.let(export) },
                            onRemove = { task?.let { pendingRemoval = listOf(it) } },
                            onOpenBrowser = { asset.browserUrl?.let(browser::openUri) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReleaseAssetCard(
    asset: ReleaseAsset,
    task: DownloadTask?,
    canDownload: Boolean,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpen: () -> Unit,
    onExport: () -> Unit,
    onRemove: () -> Unit,
    onOpenBrowser: () -> Unit,
) {
    DetailCard {
        Text(
            asset.name.ifBlank { "未命名附件" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            "${formatFileSize(asset.size)} · ${asset.contentType ?: "未知类型"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (asset.size <= 0 && task?.status != DownloadStatus.Completed) {
            Text(
                "大小未知：下载前无法检查剩余空间与容量上限，下载过程中超过上限会停止。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (!asset.hashValue.isNullOrBlank()) {
            Text(
                "${asset.hashAlgo ?: "hash"}: ${asset.hashValue}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CnbMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (task == null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Button(onClick = onDownload, enabled = canDownload) { Text("下载") }
                if (asset.browserUrl != null) {
                    TextButton(onClick = onOpenBrowser) { Text("浏览器下载") }
                }
            }
        } else {
            DownloadProgress(task)
            DownloadActions(
                task = task,
                onCancel = onCancel,
                onRetry = onRetry,
                onOpen = onOpen,
                onExport = onExport,
                onRemove = onRemove,
            )
        }
    }
}

internal fun formatFileSize(bytes: Long): String = when {
    bytes <= 0 -> "大小未知"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f KiB", bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> String.format(java.util.Locale.US, "%.1f MiB", bytes / (1024.0 * 1024))
    else -> String.format(java.util.Locale.US, "%.1f GiB", bytes / (1024.0 * 1024 * 1024))
}
