package dev.h1s97x.cnbpocket.ui.code

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.ReadingPositionStore
import dev.h1s97x.cnbpocket.core.model.RepoContent
import dev.h1s97x.cnbpocket.core.model.RepoFile
import dev.h1s97x.cnbpocket.core.model.TreeEntry
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.ErrorText
import dev.h1s97x.cnbpocket.ui.components.InlineAsyncContent
import dev.h1s97x.cnbpocket.ui.components.LazyMarkdownContent
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.MarkdownBlock
import dev.h1s97x.cnbpocket.ui.components.ReadmeContent
import dev.h1s97x.cnbpocket.ui.components.SectionHeading
import dev.h1s97x.cnbpocket.ui.components.renderMarkdownBlocks
import dev.h1s97x.cnbpocket.ui.components.repositoryFileBaseUrl
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

internal const val DEFAULT_READER_FONT_SIZE_SP = 13
internal const val MIN_READER_FONT_SIZE_SP = 10
internal const val MAX_READER_FONT_SIZE_SP = 22

@Composable
fun CodeBrowserContent(
    session: CnbSession,
    repoPath: String,
    viewModel: CodeBrowserViewModel,
    modifier: Modifier = Modifier,
    username: String? = null,
    readingPositions: ReadingPositionStore? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val fileBaseUrl: (String) -> String = { path ->
        repositoryFileBaseUrl(session.host.webBase, repoPath, state.ref, path)
    }
    val context = LocalContext.current
    var branchMenuOpen by remember { mutableStateOf(false) }
    var readerFontSize by rememberSaveable { mutableIntStateOf(DEFAULT_READER_FONT_SIZE_SP) }
    var readerSoftWrap by rememberSaveable { mutableStateOf(false) }
    val hostId = session.host.id
    val directoryKey = "${state.ref ?: ""}|${state.path}"
    val directoryListState = remember(directoryKey) {
        val saved = viewModel.savedScroll(directoryKey)
            ?: readingPositions?.load(hostId, username, repoPath, state.ref, state.path)
                ?.let { SavedScrollPosition(it.index, it.offset) }
        LazyListState(saved?.index ?: 0, saved?.offset ?: 0)
    }
    DisposableEffect(directoryKey, directoryListState) {
        onDispose {
            val index = directoryListState.firstVisibleItemIndex
            val offset = directoryListState.firstVisibleItemScrollOffset
            viewModel.saveScroll(directoryKey, index, offset)
            readingPositions?.save(hostId, username, repoPath, state.ref, state.path, index, offset)
        }
    }

    val displayPath = state.filePath ?: state.path

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { branchMenuOpen = true },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(
                    state.ref ?: "默认分支",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = { copyPath(context, displayPath.ifEmpty { "/" }) },
                contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
                Text("复制路径", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            IconButton(onClick = viewModel::refresh) {
                Icon(Icons.Default.Refresh, contentDescription = "刷新")
            }
        }
        Breadcrumbs(
            path = displayPath,
            onOpenDirectory = viewModel::openDirectory,
            onRoot = viewModel::goRoot,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        val file = state.file
        if (file != null) {
            key(state.filePath) {
                FileView(
                    state = file,
                    filePath = state.filePath,
                    ref = state.ref,
                    refreshError = state.fileRefreshError,
                    modifier = Modifier.weight(1f),
                    fontSizeSp = readerFontSize,
                    onFontSizeChange = { readerFontSize = it.coerceIn(MIN_READER_FONT_SIZE_SP, MAX_READER_FONT_SIZE_SP) },
                    softWrap = readerSoftWrap,
                    onSoftWrapChange = { readerSoftWrap = it },
                    onRetry = { state.filePath?.let(viewModel::openFile) },
                    onRetryRefresh = viewModel::refresh,
                    onCloseFile = viewModel::closeFile,
                    onGoRoot = viewModel::goRoot,
                    fileBaseUrl = fileBaseUrl,
                    onOpenRepoPath = viewModel::openLink,
                    initialPosition = state.filePath?.let { path ->
                        readingPositions?.load(hostId, username, repoPath, state.ref, path)
                            ?.let { SavedScrollPosition(it.index, it.offset) }
                            ?: viewModel.savedScroll("file|${state.ref ?: ""}|$path")
                    },
                    onSavePosition = { index, offset ->
                        state.filePath?.let { path ->
                            viewModel.saveScroll("file|${state.ref ?: ""}|$path", index, offset)
                            readingPositions?.save(hostId, username, repoPath, state.ref, path, index, offset)
                        }
                    },
                )
            }
        } else {
            DirectoryView(
                state = state,
                modifier = Modifier.weight(1f),
                listState = directoryListState,
                onRetry = viewModel::refresh,
                onRetryReadme = viewModel::refresh,
                onQueryChange = viewModel::setDirectoryQuery,
                onOpen = viewModel::open,
                onGoRoot = viewModel::goRoot,
                fileBaseUrl = fileBaseUrl,
                onOpenRepoPath = viewModel::openLink,
            )
        }
    }

    if (branchMenuOpen) {
        BranchPickerDialog(
            state = state,
            onQueryChange = viewModel::setBranchQuery,
            onRetry = viewModel::retryBranches,
            onLoadMore = viewModel::loadMoreBranches,
            onSelect = { ref ->
                branchMenuOpen = false
                viewModel.selectRef(ref)
            },
            onDismiss = { branchMenuOpen = false },
        )
    }
}

private fun copyPath(context: Context, path: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("CNB 仓库路径", path))
    Toast.makeText(context, "已复制路径", Toast.LENGTH_SHORT).show()
}

private fun copyContent(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("CNB 文件内容", text))
    Toast.makeText(context, "已复制内容", Toast.LENGTH_SHORT).show()
}

@Composable
private fun Breadcrumbs(
    path: String,
    onOpenDirectory: (String) -> Unit,
    onRoot: () -> Unit,
) {
    val parts = path.split('/').filter { it.isNotEmpty() }
    val scrollState = rememberScrollState()
    LaunchedEffect(path, scrollState.maxValue) {
        if (scrollState.maxValue > 0) scrollState.scrollTo(scrollState.maxValue)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 8.dp)
            .testTag("breadcrumbs"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (parts.isEmpty()) {
            Text(
                "根目录",
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        } else {
            Crumb("根目录", onClick = onRoot)
        }
        var accumulated = ""
        parts.forEachIndexed { index, part ->
            Text(
                "/",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = CnbMono,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 1.dp),
            )
            accumulated = if (accumulated.isEmpty()) part else "$accumulated/$part"
            val target = accumulated
            if (index == parts.lastIndex) {
                Text(
                    part,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = CnbMono,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            } else {
                Crumb(part, onClick = { onOpenDirectory(target) })
            }
        }
    }
}

@Composable
private fun Crumb(text: String, onClick: () -> Unit) {
    Text(
        text,
        modifier = Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        style = MaterialTheme.typography.labelLarge,
        fontFamily = CnbMono,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
    )
}

@Composable
private fun BranchPickerDialog(
    state: CodeBrowserUiState,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "选择分支",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭分支面板")
                    }
                }
                OutlinedTextField(
                    value = state.branchQuery,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth().testTag("branch-search"),
                    label = { Text("搜索分支") },
                    placeholder = { Text("输入分支名查询") },
                    singleLine = true,
                    trailingIcon = if (state.branchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "清空分支搜索")
                            }
                        }
                    } else {
                        null
                    },
                )
                Box(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 360.dp),
                ) {
                    when (val branches = state.branches) {
                        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp).semantics { contentDescription = "分支加载中" },
                                strokeWidth = 2.dp,
                            )
                        }
                        is UiState.Failed -> Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            ErrorText(branches.error)
                            Button(onClick = onRetry, modifier = Modifier.padding(top = 10.dp)) { Text("重试") }
                        }
                        is UiState.Ready -> LazyColumn(
                            modifier = Modifier.fillMaxSize().testTag("branch-list"),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (state.branchQuery.isBlank()) {
                                item(key = "\u0000default") {
                                    BranchRow(
                                        name = "默认分支",
                                        selected = state.ref == null,
                                        onClick = { onSelect(null) },
                                    )
                                }
                            }
                            items(branches.value, key = { it.name }) { branch ->
                                BranchRow(
                                    name = branch.name,
                                    selected = state.ref == branch.name,
                                    onClick = { onSelect(branch.name) },
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            if (branches.value.isEmpty()) {
                                item {
                                    EmptyBox(
                                        if (state.branchQuery.isBlank()) "这个仓库还没有分支。" else "没有匹配「${state.branchQuery.trim()}」的分支。",
                                    )
                                }
                            }
                            item {
                                LoadMoreRow(
                                    loading = state.branchLoadingMore,
                                    hasMore = state.branchHasMore,
                                    error = if (state.branchLoadMoreFailed) "加载更多失败" else null,
                                    onLoadMore = onLoadMore,
                                    onRetry = onLoadMore,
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
private fun BranchRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            name,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = CnbMono,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (selected) {
            Text(
                "当前",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun DirectoryView(
    state: CodeBrowserUiState,
    modifier: Modifier,
    listState: LazyListState,
    onRetry: () -> Unit,
    onRetryReadme: () -> Unit,
    onQueryChange: (String) -> Unit,
    onOpen: (TreeEntry) -> Unit,
    onGoRoot: () -> Unit,
    fileBaseUrl: (String) -> String,
    onOpenRepoPath: (String, Boolean) -> Unit,
) {
    val directory = state.directory
    if (directory is UiState.Failed && directory.error is CnbException.NotFound && state.path.isNotEmpty()) {
        MissingPathView(
            message = "当前分支没有这个目录：${state.path}",
            modifier = modifier,
            onRetry = onRetry,
            onGoRoot = onGoRoot,
        )
        return
    }
    AsyncContent(state = directory, modifier = modifier, onRetry = onRetry) { content ->
        val query = state.directoryQuery.trim()
        val entries = content.entries
            .sortedWith(compareByDescending<TreeEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
            .filter { query.isEmpty() || it.name.contains(query, ignoreCase = true) }
        Column(modifier.fillMaxSize()) {
            OutlinedTextField(
                value = state.directoryQuery,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("directory-filter"),
                label = { Text("筛选当前目录") },
                placeholder = { Text("输入文件名筛选") },
                singleLine = true,
                trailingIcon = if (state.directoryQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "清空目录筛选")
                        }
                    }
                } else {
                    null
                },
            )
            if (query.isNotEmpty()) {
                Text(
                    "仅筛选当前目录，不搜索子目录",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("directory-list"),
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (content.entries.isEmpty()) {
                    item { EmptyBox("这个目录是空的。") }
                } else if (entries.isEmpty()) {
                    item { EmptyBox("当前目录没有匹配「$query」的文件。") }
                }
                items(entries, key = { it.path }) { entry ->
                    EntryRow(entry = entry, onClick = { onOpen(entry) })
                }
                val readme = state.readme
                if (readme != null) {
                    item { SectionHeading("README") }
                    item {
                        InlineAsyncContent(state = readme, onRetry = onRetryReadme) { file ->
                            ReadmeCard(
                                file = file,
                                baseUrl = fileBaseUrl(file.path),
                                onOpenRepoPath = onOpenRepoPath,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: TreeEntry, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (entry.isDirectory) FolderIcon else FileIcon,
                contentDescription = if (entry.isDirectory) "文件夹" else "文件",
                tint = if (entry.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Text(
                entry.name,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = CnbMono,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ReadmeCard(
    file: RepoFile,
    baseUrl: String,
    onOpenRepoPath: (String, Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReadmeContent(
                file = file,
                baseUrl = baseUrl,
                documentPath = file.path,
                onOpenRepoPath = onOpenRepoPath,
                showToc = true,
            )
        }
    }
}

@Composable
private fun MissingPathView(
    message: String,
    modifier: Modifier,
    onRetry: () -> Unit,
    onGoRoot: () -> Unit,
    onCloseFile: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onCloseFile != null) {
                TextButton(onClick = onCloseFile) { Text("返回目录") }
            }
            TextButton(onClick = onRetry) { Text("重试") }
            TextButton(onClick = onGoRoot) { Text("回到根目录") }
        }
    }
}

@Composable
private fun FileView(
    state: UiState<RepoFile>,
    filePath: String?,
    ref: String?,
    refreshError: CnbException?,
    modifier: Modifier,
    fontSizeSp: Int,
    onFontSizeChange: (Int) -> Unit,
    softWrap: Boolean,
    onSoftWrapChange: (Boolean) -> Unit,
    onRetry: () -> Unit,
    onRetryRefresh: () -> Unit,
    onCloseFile: () -> Unit,
    onGoRoot: () -> Unit,
    fileBaseUrl: (String) -> String,
    onOpenRepoPath: (String, Boolean) -> Unit,
    initialPosition: SavedScrollPosition? = null,
    onSavePosition: (Int, Int) -> Unit = { _, _ -> },
) {
    if (state is UiState.Failed && state.error is CnbException.NotFound) {
        MissingPathView(
            message = "当前分支没有这个文件：${filePath.orEmpty()}",
            modifier = modifier,
            onRetry = onRetry,
            onGoRoot = onGoRoot,
            onCloseFile = onCloseFile,
        )
        return
    }
    AsyncContent(state = state, modifier = modifier, onRetry = onRetry) { file ->
        val isMarkdown = file.path.endsWith(".md", ignoreCase = true) || file.path.endsWith(".markdown", ignoreCase = true)
        val text = file.text
        when {
            text == null -> UnsupportedFileContent(
                file = file,
                ref = ref,
                refreshError = refreshError,
                modifier = modifier,
                fileBaseUrl = fileBaseUrl(file.path),
                onRetryRefresh = onRetryRefresh,
            )
            text.isEmpty() -> EmptyFileContent(
                file = file,
                ref = ref,
                refreshError = refreshError,
                modifier = modifier,
                onRetryRefresh = onRetryRefresh,
            )
            else -> TextFileContent(
                file = file,
                text = text,
                isMarkdown = isMarkdown,
                ref = ref,
                refreshError = refreshError,
                modifier = modifier,
                fontSizeSp = fontSizeSp,
                onFontSizeChange = onFontSizeChange,
                softWrap = softWrap,
                onSoftWrapChange = onSoftWrapChange,
                onRetryRefresh = onRetryRefresh,
                fileBaseUrl = fileBaseUrl,
                onOpenRepoPath = onOpenRepoPath,
                initialPosition = initialPosition,
                onSavePosition = onSavePosition,
            )
        }
    }
}

@Composable
private fun UnsupportedFileContent(
    file: RepoFile,
    ref: String?,
    refreshError: CnbException?,
    modifier: Modifier,
    fileBaseUrl: String,
    onRetryRefresh: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FileMeta(file, ref, refreshError, onRetryRefresh)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    file.unsupportedReason ?: "这个文件暂时看不了。",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "应用内只直接阅读文本内容，可以到浏览器查看原始文件。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = { uriHandler.openUri(fileBaseUrl) }) {
                    Text("在浏览器打开原始文件")
                }
            }
        }
    }
}

@Composable
private fun EmptyFileContent(
    file: RepoFile,
    ref: String?,
    refreshError: CnbException?,
    modifier: Modifier,
    onRetryRefresh: () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FileMeta(file, ref, refreshError, onRetryRefresh)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                "这个文件是空的。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

@Composable
private fun TextFileContent(
    file: RepoFile,
    text: String,
    isMarkdown: Boolean,
    ref: String?,
    refreshError: CnbException?,
    modifier: Modifier,
    fontSizeSp: Int,
    onFontSizeChange: (Int) -> Unit,
    softWrap: Boolean,
    onSoftWrapChange: (Boolean) -> Unit,
    onRetryRefresh: () -> Unit,
    fileBaseUrl: (String) -> String,
    onOpenRepoPath: (String, Boolean) -> Unit,
    initialPosition: SavedScrollPosition?,
    onSavePosition: (Int, Int) -> Unit,
) {
    val context = LocalContext.current
    var markdownSource by remember(file.path) { mutableStateOf(false) }
    val renderedMarkdown = isMarkdown && !markdownSource
    var findOpen by remember(file.path) { mutableStateOf(false) }
    var findQuery by remember(file.path) { mutableStateOf("") }
    var findCursor by remember(file.path) { mutableIntStateOf(0) }
    var focusLine by remember(file.path) { mutableStateOf<Int?>(null) }
    var focusBlock by remember(file.path) { mutableStateOf<Int?>(null) }
    var focusToken by remember(file.path) { mutableIntStateOf(0) }
    var jumpDialogOpen by remember(file.path) { mutableStateOf(false) }

    val lines = remember(text) { text.split('\n') }
    val lineCount = lines.size
    val chunks = remember(text) { chunkCodeLines(text) }
    val markdownBlocks = remember(text, isMarkdown) {
        if (isMarkdown) renderMarkdownBlocks(text).blocks else emptyList()
    }
    val codeMatches = remember(text, findQuery, renderedMarkdown) {
        if (!renderedMarkdown) findCodeMatches(text, findQuery) else CodeSearchResult(emptyList(), emptyMap())
    }
    val renderedMatches = remember(markdownBlocks, findQuery, renderedMarkdown) {
        if (renderedMarkdown) findMarkdownMatches(markdownBlocks, findQuery) else emptyList()
    }
    val totalMatches = if (renderedMarkdown) renderedMatches.size else codeMatches.matches.size
    val currentMatch = if (renderedMarkdown) null else codeMatches.matches.getOrNull(findCursor)
    val currentQuery = findQuery.takeIf { it.isNotBlank() }

    fun applyFocus(index: Int) {
        if (renderedMarkdown) {
            focusBlock = renderedMatches.getOrNull(index)?.blockIndex
            focusLine = null
        } else {
            focusLine = codeMatches.matches.getOrNull(index)?.line
            focusBlock = null
        }
        focusToken += 1
    }

    LaunchedEffect(findQuery, renderedMarkdown, findOpen) {
        findCursor = 0
        focusLine = null
        focusBlock = null
        if (findOpen && findQuery.isNotBlank()) {
            val count = if (renderedMarkdown) renderedMatches.size else codeMatches.matches.size
            if (count > 0) applyFocus(0)
        }
    }

    val codeListState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialPosition?.index ?: 0,
        initialFirstVisibleItemScrollOffset = initialPosition?.offset ?: 0,
    )
    DisposableEffect(file.path, renderedMarkdown, codeListState) {
        onDispose {
            if (!renderedMarkdown) {
                onSavePosition(
                    codeListState.firstVisibleItemIndex,
                    codeListState.firstVisibleItemScrollOffset,
                )
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            FileMeta(file, ref, refreshError, onRetryRefresh)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp)
                .testTag("file-toolbar"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    findOpen = !findOpen
                    if (!findOpen) {
                        findQuery = ""
                        findCursor = 0
                        focusLine = null
                        focusBlock = null
                    }
                },
            ) { Text("查找") }
            if (renderedMarkdown) {
                TextButton(onClick = { markdownSource = true }) { Text("源码") }
            } else {
                if (isMarkdown) {
                    TextButton(onClick = { markdownSource = false }) { Text("渲染") }
                }
                TextButton(onClick = { jumpDialogOpen = true }) { Text("跳行") }
                TextButton(onClick = { onSoftWrapChange(!softWrap) }) {
                    Text(if (softWrap) "换行：开" else "换行：关")
                }
                TextButton(
                    onClick = { onFontSizeChange(fontSizeSp - 1) },
                    modifier = Modifier.semantics { contentDescription = "减小字号" },
                ) { Text("A-") }
                Text(
                    "字号 $fontSizeSp",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
                TextButton(
                    onClick = { onFontSizeChange(fontSizeSp + 1) },
                    modifier = Modifier.semantics { contentDescription = "增大字号" },
                ) { Text("A+") }
            }
            TextButton(onClick = { copyContent(context, text) }) { Text("复制内容") }
        }
        if (findOpen) {
            FindBar(
                query = findQuery,
                onQueryChange = {
                    findQuery = it
                    findCursor = 0
                },
                total = totalMatches,
                cursor = findCursor,
                truncated = file.truncated,
                onPrevious = {
                    if (totalMatches > 0) {
                        val next = (findCursor - 1 + totalMatches) % totalMatches
                        findCursor = next
                        applyFocus(next)
                    }
                },
                onNext = {
                    if (totalMatches > 0) {
                        val next = (findCursor + 1) % totalMatches
                        findCursor = next
                        applyFocus(next)
                    }
                },
                onClose = {
                    findOpen = false
                    findQuery = ""
                    findCursor = 0
                    focusLine = null
                    focusBlock = null
                },
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (renderedMarkdown) {
                LazyMarkdownContent(
                    markdown = text,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                    baseUrl = fileBaseUrl(file.path),
                    documentPath = file.path,
                    onOpenRepoPath = onOpenRepoPath,
                    showToc = true,
                    highlightQuery = currentQuery,
                    focusBlock = focusBlock,
                    focusToken = focusToken,
                    fileTruncated = file.truncated,
                )
            } else {
                CodeFileView(
                    file = file,
                    text = text,
                    chunks = chunks,
                    fontSizeSp = fontSizeSp,
                    softWrap = softWrap,
                    matchesByLine = codeMatches.byLine,
                    currentMatch = currentMatch,
                    focusLine = focusLine,
                    focusToken = focusToken,
                    listState = codeListState,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (jumpDialogOpen) {
        JumpLineDialog(
            lineCount = lineCount,
            onDismiss = { jumpDialogOpen = false },
            onJump = { line ->
                jumpDialogOpen = false
                focusLine = (line - 1).coerceIn(0, (lineCount - 1).coerceAtLeast(0))
                focusBlock = null
                focusToken += 1
            },
        )
    }
}

@Composable
private fun FindBar(
    query: String,
    onQueryChange: (String) -> Unit,
    total: Int,
    cursor: Int,
    truncated: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().testTag("file-find"),
            label = { Text("文件内查找") },
            placeholder = { Text("输入要查找的文本") },
            singleLine = true,
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "清空查找")
                    }
                }
            } else {
                null
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val status = when {
                query.isBlank() -> "输入关键字查找已载入内容"
                total == 0 -> "没有找到匹配"
                else -> "第 ${cursor.coerceIn(0, (total - 1).coerceAtLeast(0)) + 1} / $total 个"
            }
            Text(
                status,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (truncated) {
                Text(
                    "只搜索已载入部分",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = onPrevious,
                enabled = total > 0,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) { Text("上一个") }
            TextButton(
                onClick = onNext,
                enabled = total > 0,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) { Text("下一个") }
            IconButton(onClick = onClose) {
                Icon(Icons.Default.Close, contentDescription = "关闭查找")
            }
        }
    }
}

@Composable
private fun JumpLineDialog(
    lineCount: Int,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit,
) {
    var input by remember { mutableStateOf("") }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 3.dp,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "跳转到行",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "关闭跳行")
                    }
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { value -> input = value.filter { it.isDigit() } },
                    modifier = Modifier.fillMaxWidth().testTag("jump-line-input"),
                    label = { Text("行号") },
                    placeholder = { Text("1 – $lineCount") },
                    supportingText = { Text("范围 1 – $lineCount") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    TextButton(
                        onClick = {
                            val line = input.toIntOrNull() ?: return@TextButton
                            onJump(line.coerceIn(1, lineCount.coerceAtLeast(1)))
                        },
                        enabled = input.toIntOrNull() != null && lineCount > 0,
                    ) { Text("跳转") }
                }
            }
        }
    }
}

@Composable
private fun FileMeta(
    file: RepoFile,
    ref: String?,
    refreshError: CnbException?,
    onRetryRefresh: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            file.path,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = CnbMono,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val status = buildString {
            append(ref ?: "默认分支")
            append(" · ")
            append(formatFileSize(file.size))
            if (file.truncated) append(" · 仅显示开头部分")
        }
        Text(
            status,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (refreshError != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "文件刷新失败，保留上次内容。",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetryRefresh) { Text("重试") }
            }
        }
    }
}

@Composable
private fun TruncationNotice() {
    Text(
        "文件较大，只显示开头部分。",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CodeFileView(
    file: RepoFile,
    text: String,
    chunks: List<CodeChunk>,
    fontSizeSp: Int,
    softWrap: Boolean,
    matchesByLine: Map<Int, List<IntRange>>,
    currentMatch: CodeMatch?,
    focusLine: Int?,
    focusToken: Int,
    listState: LazyListState,
    modifier: Modifier,
) {
    val lineCount = remember(text) { text.count { it == '\n' } + 1 }
    val monoStyle = MaterialTheme.typography.bodySmall.copy(
        fontFamily = CnbMono,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.45f).sp,
    )
    val digitWidth = with(LocalDensity.current) { (fontSizeSp * 0.62f).sp.toDp() }
    val gutterWidth = digitWidth * lineCount.toString().length + 12.dp
    val horizontalStates = remember(file.path) { mutableMapOf<Int, ScrollState>() }
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    val currentHighlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)

    LaunchedEffect(focusToken) {
        val line = focusLine
        if (line != null) {
            val index = chunks.indexOfFirst { line >= it.startLine && line < it.startLine + it.lines.size }
            if (index >= 0) listState.scrollToItem(index)
        }
    }

    fun highlightedLine(lineNumber: Int, line: String): AnnotatedString {
        val ranges = matchesByLine[lineNumber]
        if (ranges.isNullOrEmpty()) return AnnotatedString(line)
        return buildAnnotatedString {
            var position = 0
            ranges.forEach { range ->
                val start = range.first.coerceIn(0, line.length)
                val end = (range.last + 1).coerceIn(start, line.length)
                if (start > position) append(line.substring(position, start))
                val isCurrent = currentMatch?.line == lineNumber && currentMatch.range == range
                withStyle(SpanStyle(background = if (isCurrent) currentHighlightColor else highlightColor)) {
                    append(line.substring(start, end))
                }
                position = end
            }
            if (position < line.length) append(line.substring(position))
        }
    }

    fun highlightedChunk(chunk: CodeChunk): AnnotatedString = buildAnnotatedString {
        chunk.lines.forEachIndexed { offset, line ->
            if (offset > 0) append('\n')
            append(highlightedLine(chunk.startLine + offset, line))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("code-file"),
        state = listState,
        contentPadding = PaddingValues(bottom = 12.dp),
    ) {
        itemsIndexed(chunks, key = { _, chunk -> chunk.startLine }) { index, chunk ->
            if (softWrap) {
                SelectionContainer {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                        chunk.lines.forEachIndexed { offset, line ->
                            val lineNumber = chunk.startLine + offset
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    "${lineNumber + 1}",
                                    modifier = Modifier.width(gutterWidth).padding(end = 8.dp),
                                    style = monoStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                )
                                Text(
                                    highlightedLine(lineNumber, line),
                                    modifier = Modifier.weight(1f).padding(end = 16.dp),
                                    style = monoStyle,
                                    softWrap = true,
                                )
                            }
                        }
                    }
                }
            } else {
                val numberColumn = buildString {
                    for (line in chunk.startLine until chunk.startLine + chunk.lines.size) {
                        if (isNotEmpty()) append('\n')
                        append(line + 1)
                    }
                }
                val scroll = horizontalStates.getOrPut(index) { ScrollState(0) }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        numberColumn,
                        modifier = Modifier.width(gutterWidth).padding(end = 8.dp),
                        style = monoStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                    Box(
                        modifier = Modifier.weight(1f).horizontalScroll(scroll).padding(end = 16.dp),
                    ) {
                        SelectionContainer {
                            Text(
                                highlightedChunk(chunk),
                                style = monoStyle,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
        if (file.truncated) {
            item(key = "truncated") {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    TruncationNotice()
                }
            }
        }
    }
}

internal data class CodeChunk(val startLine: Int, val lines: List<String>)

internal fun chunkCodeLines(
    text: String,
    maxLines: Int = 8,
    maxChars: Int = 1_600,
): List<CodeChunk> {
    val lines = text.split('\n')
    val chunks = mutableListOf<CodeChunk>()
    var start = 0
    var current = mutableListOf<String>()
    var chars = 0
    lines.forEachIndexed { index, line ->
        if (current.isNotEmpty() && (current.size >= maxLines || chars + line.length > maxChars)) {
            chunks += CodeChunk(start, current)
            current = mutableListOf()
            chars = 0
            start = index
        }
        current += line
        chars += line.length + 1
    }
    if (current.isNotEmpty()) chunks += CodeChunk(start, current)
    return chunks
}

internal data class CodeMatch(val line: Int, val range: IntRange)

internal data class CodeSearchResult(
    val matches: List<CodeMatch>,
    val byLine: Map<Int, List<IntRange>>,
)

internal fun findCodeMatches(text: String, query: String): CodeSearchResult {
    if (query.isEmpty()) return CodeSearchResult(emptyList(), emptyMap())
    val matches = mutableListOf<CodeMatch>()
    val byLine = mutableMapOf<Int, MutableList<IntRange>>()
    text.split('\n').forEachIndexed { lineIndex, line ->
        var index = 0
        while (index <= line.length - query.length) {
            val found = line.indexOf(query, index, ignoreCase = true)
            if (found < 0) break
            val range = found until (found + query.length)
            matches += CodeMatch(lineIndex, range)
            byLine.getOrPut(lineIndex) { mutableListOf() } += range
            index = found + query.length
        }
    }
    return CodeSearchResult(matches, byLine)
}

internal data class MarkdownMatch(val blockIndex: Int)

internal fun markdownSearchableText(block: MarkdownBlock): String = when (block) {
    is MarkdownBlock.Heading -> block.text
    is MarkdownBlock.Paragraph -> block.text
    is MarkdownBlock.Code -> block.code
    is MarkdownBlock.Quote -> block.lines.joinToString("\n")
    is MarkdownBlock.Listing -> block.items.joinToString("\n")
    is MarkdownBlock.Table -> block.rows.joinToString("\n")
    MarkdownBlock.Divider -> ""
}

internal fun findMarkdownMatches(blocks: List<MarkdownBlock>, query: String): List<MarkdownMatch> {
    if (query.isEmpty()) return emptyList()
    val matches = mutableListOf<MarkdownMatch>()
    blocks.forEachIndexed { index, block ->
        val text = markdownSearchableText(block)
        var position = 0
        while (position <= text.length - query.length) {
            val found = text.indexOf(query, position, ignoreCase = true)
            if (found < 0) break
            matches += MarkdownMatch(index)
            position = found + query.length
        }
    }
    return matches
}

internal fun formatFileSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${(bytes / 102.4).toInt() / 10.0} KB"
    else -> "${(bytes / (1024 * 102.4)).toInt() / 10.0} MB"
}

private val FolderIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Folder",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(10f, 4f)
            horizontalLineTo(4f)
            curveTo(2.9f, 4f, 2f, 4.9f, 2f, 6f)
            verticalLineTo(18f)
            curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
            horizontalLineTo(20f)
            curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
            verticalLineTo(8f)
            curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f)
            horizontalLineTo(12f)
            close()
        }
    }.build()
}

private val FileIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "File",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 2f)
            curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f)
            verticalLineTo(20f)
            curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f)
            horizontalLineTo(18f)
            curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f)
            verticalLineTo(8f)
            lineTo(14f, 2f)
            close()
            moveTo(13f, 4.5f)
            lineTo(17.5f, 9f)
            horizontalLineTo(13f)
            close()
        }
    }.build()
}
