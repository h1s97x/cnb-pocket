package dev.h1s97x.cnbpocket.ui.download

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.DownloadStatus
import dev.h1s97x.cnbpocket.data.model.DownloadTask
import dev.h1s97x.cnbpocket.data.model.Verification
import dev.h1s97x.cnbpocket.data.repo.DownloadManager
import dev.h1s97x.cnbpocket.ui.components.DetailCard
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.release.formatFileSize
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    session: CnbSession,
    username: String?,
    downloads: DownloadManager,
    onBack: () -> Unit,
) {
    val tasks by downloads.tasks.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val export = rememberExporter()
    val mine = remember(tasks, session.host.id, username) {
        tasks.filter { it.hostId == session.host.id && it.username == username }
            .sortedByDescending { it.createdAt }
    }
    val used = remember(mine) { mine.sumOf { it.bytes } }
    var pendingRemoval by remember(session, username) { mutableStateOf<List<DownloadTask>?>(null) }

    pendingRemoval?.let { selected ->
        DownloadRemovalDialog(session, downloads, selected, onDismiss = { pendingRemoval = null })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "下载记录",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DetailCard {
                    Text(
                        "已用 ${formatFileSize(used)} / 上限 ${formatFileSize(DownloadManager.CAP_BYTES)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "文件存在应用私有目录，卸载应用会一起删除；要长期保存请用「导出」。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "大小未知的附件下载前无法检查空间与上限，也不计入已用容量；下载中超过上限会停止，完成后按实际大小计入。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (username.isNullOrBlank()) {
                        Text(
                            "无法确认当前账号，下载记录暂不可用。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        TextButton(
                            onClick = { pendingRemoval = mine.filter { it.status != DownloadStatus.Running } },
                            enabled = mine.any { it.status != DownloadStatus.Running },
                        ) {
                            Text("清理已结束的任务")
                        }
                    }
                }
            }
            if (mine.isEmpty()) {
                item { EmptyBox("这个账号还没有下载记录。") }
            }
            items(mine, key = { it.id }) { task ->
                DetailCard {
                    Text(
                        task.asset.name.ifBlank { "未命名附件" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        listOf(task.repoPath, formatFileSize(task.bytes)).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (task.asset.size <= 0 && task.status != DownloadStatus.Completed) {
                        Text(
                            "大小未知 · 下载前无法检查空间与上限，超过上限会停止。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    DownloadProgress(task)
                    DownloadActions(
                        task = task,
                        onCancel = { downloads.cancel(task.id) },
                        onRetry = { downloads.retry(session, task.id) },
                        onOpen = { downloads.uriFor(task)?.let { openDownload(context, it, task.asset.mimeType) } },
                        onExport = { export(task) },
                        onRemove = { pendingRemoval = listOf(task) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun DownloadRemovalDialog(
    session: CnbSession,
    downloads: DownloadManager,
    selected: List<DownloadTask>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val files = selected.filter { it.filePath != null }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("删除下载记录？") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("将删除当前账号的 ${selected.size} 条已结束任务记录。")
                if (selected.size == 1) {
                    Text(selected.first().asset.name.ifBlank { "未命名附件" })
                }
                Text(
                    if (files.isEmpty()) "这些记录没有关联的已下载文件。"
                    else "同时删除应用内的 ${files.size} 个下载文件，约 ${formatFileSize(files.sumOf { it.bytes })}。",
                )
                Text("已导出到其他位置的副本不受影响。此操作无法撤销。")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                val removed = downloads.remove(session, selected)
                Toast.makeText(
                    context,
                    if (removed == selected.size) "已删除 $removed 条记录。"
                    else "部分记录未删除，账号、任务或文件状态可能已变化，请重新确认。",
                    Toast.LENGTH_LONG,
                ).show()
            }) {
                Text(if (files.isEmpty()) "删除记录" else "删除记录和文件")
            }
        },
    )
}

internal fun statusLabel(task: DownloadTask): String = when (task.status) {
    DownloadStatus.Running -> if (task.total > 0) {
        "下载中 ${formatFileSize(task.downloaded)} / ${formatFileSize(task.total)}"
    } else {
        "下载中 ${formatFileSize(task.downloaded)}（总大小未知）"
    }
    DownloadStatus.Completed -> when (task.verification) {
        Verification.Matched -> "已完成 · 校验一致"
        Verification.Unsupported -> "已完成 · 未校验（接口给的算法不支持）"
        Verification.NotProvided -> "已完成 · 未校验（接口没给校验值）"
    }
    DownloadStatus.Failed -> "失败：${task.error ?: "未知错误"}"
    DownloadStatus.Cancelled -> "已取消"
}

@Composable
internal fun DownloadProgress(task: DownloadTask, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            statusLabel(task),
            style = MaterialTheme.typography.bodySmall,
            color = if (task.status == DownloadStatus.Failed) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (task.status == DownloadStatus.Running) {
            if (task.total > 0) {
                val percent = (task.downloaded * 100 / task.total).toInt()
                LinearProgressIndicator(
                    progress = { (task.downloaded.toFloat() / task.total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "下载进度 $percent%" },
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "下载进度" },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DownloadActions(
    task: DownloadTask,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onOpen: () -> Unit,
    onExport: () -> Unit,
    onRemove: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        when (task.status) {
            DownloadStatus.Running -> TextButton(onClick = onCancel) { Text("取消") }
            DownloadStatus.Completed -> {
                TextButton(onClick = onOpen) { Text("打开") }
                TextButton(onClick = onExport) { Text("导出") }
            }
            DownloadStatus.Failed, DownloadStatus.Cancelled -> TextButton(onClick = onRetry) { Text("重试") }
        }
        if (task.status != DownloadStatus.Running) {
            TextButton(onClick = onRemove) { Text("删除") }
        }
    }
}

internal fun openDownload(context: Context, uri: Uri, mimeType: String) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, mimeType)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(Intent.createChooser(intent, "打开附件"))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "没有能打开这类文件的应用。", Toast.LENGTH_LONG).show()
    }
}

/** 导出走系统文件选择器，由用户决定存到哪里；复制失败只提示，不动原文件。 */
@Composable
internal fun rememberExporter(): (DownloadTask) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<DownloadTask?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val task = pending ?: return@rememberLauncherForActivityResult
        pending = null
        val target = result.data?.data ?: return@rememberLauncherForActivityResult
        val source = task.filePath?.let(::File) ?: return@rememberLauncherForActivityResult
        scope.launch {
            val exported = runCatching { copyTo(context, source, target) }.isSuccess
            Toast.makeText(
                context,
                if (exported) "已导出 ${task.asset.name}。" else "导出失败。",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    return { task ->
        pending = task
        launcher.launch(
            Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(task.asset.mimeType)
                .putExtra(Intent.EXTRA_TITLE, task.asset.name.ifBlank { "release-asset" }),
        )
    }
}

private suspend fun copyTo(context: Context, source: File, target: Uri) = withContext(Dispatchers.IO) {
    context.contentResolver.openOutputStream(target)?.use { output ->
        source.inputStream().use { input -> input.copyTo(output) }
    } ?: throw IOException("无法写入所选位置")
}
