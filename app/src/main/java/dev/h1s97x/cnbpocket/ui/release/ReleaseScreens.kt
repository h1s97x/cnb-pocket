package dev.h1s97x.cnbpocket.ui.release

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.Release
import dev.h1s97x.cnbpocket.data.model.ReleaseAsset
import dev.h1s97x.cnbpocket.data.repo.ReleaseAssetDownloader
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.DetailCard
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.ErrorText
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.SectionHeading
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReleaseListScreen(
    session: CnbSession,
    repoPath: String,
    repositories: RepoRepository,
    onBack: () -> Unit,
    onOpenRelease: (String) -> Unit,
    viewModel: ReleaseListViewModel = viewModel(factory = viewModelFactory {
        initializer { ReleaseListViewModel(session, repoPath, repositories) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Releases", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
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
            state = state.releases,
            modifier = Modifier.padding(padding),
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

@Composable
private fun ReleaseCard(release: Release, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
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
    downloader: ReleaseAssetDownloader,
    onBack: () -> Unit,
    viewModel: ReleaseDetailViewModel = viewModel(factory = viewModelFactory {
        initializer { ReleaseDetailViewModel(session, repoPath, releaseId, repositories, downloader) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val browser = LocalUriHandler.current

    LaunchedEffect(state.openedAsset) {
        state.openedAsset?.let { opened ->
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(opened.uri, opened.mimeType)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            try {
                context.startActivity(Intent.createChooser(intent, "打开 Release 附件"))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "没有能打开这类文件的应用。", Toast.LENGTH_LONG).show()
            }
            viewModel.onFileOpened()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Release", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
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
            state = state.release,
            modifier = Modifier.padding(padding),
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
                            SelectionContainer {
                                Text(it, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }

                item { SectionHeading("附件 · ${release.assets.size}") }
                state.downloadError?.let { error ->
                    item {
                        DetailCard {
                            ErrorText(error)
                            state.failedAsset?.let { asset ->
                                TextButton(onClick = { viewModel.download(asset) }) { Text("重试下载") }
                            }
                        }
                    }
                }
                if (release.assets.isEmpty()) {
                    item { EmptyBox("这个 Release 没有附件。") }
                }
                items(release.assets, key = { it.id.ifBlank { it.name } }) { asset ->
                    ReleaseAssetCard(
                        asset = asset,
                        downloading = state.downloadingAssetId == asset.id.ifBlank { asset.name },
                        downloadEnabled = state.downloadingAssetId == null,
                        onDownload = { viewModel.download(asset) },
                        onOpenBrowser = { asset.browserUrl?.let(browser::openUri) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseAssetCard(
    asset: ReleaseAsset,
    downloading: Boolean,
    downloadEnabled: Boolean,
    onDownload: () -> Unit,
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
        if (!asset.hashValue.isNullOrBlank()) {
            Text(
                "${asset.hashAlgo ?: "hash"}: ${asset.hashValue}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = CnbMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(onClick = onDownload, enabled = downloadEnabled) {
                if (downloading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("下载中…", modifier = Modifier.padding(start = 8.dp))
                } else {
                    Text("下载并打开")
                }
            }
            if (asset.browserUrl != null) {
                TextButton(onClick = onOpenBrowser, enabled = downloadEnabled) { Text("浏览器下载") }
            }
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
