package dev.h1s97x.cnbpocket.ui.code

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.model.RepoContent
import dev.h1s97x.cnbpocket.data.model.RepoFile
import dev.h1s97x.cnbpocket.data.model.TreeEntry
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.EmptyBox
import dev.h1s97x.cnbpocket.ui.components.InlineAsyncContent
import dev.h1s97x.cnbpocket.ui.components.MarkdownContent
import dev.h1s97x.cnbpocket.ui.components.SectionHeading
import dev.h1s97x.cnbpocket.ui.components.StatusChip
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeBrowserScreen(
    session: CnbSession,
    repoPath: String,
    repositories: RepoRepository,
    onBack: () -> Unit,
    viewModel: CodeBrowserViewModel = viewModel(factory = viewModelFactory {
        initializer { CodeBrowserViewModel(session, repoPath, repositories) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var branchMenuOpen by remember { mutableStateOf(false) }

    BackHandler { if (!viewModel.goUp()) onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            state.file?.let { "文件预览" } ?: state.path.ifEmpty { "代码与文件" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                    IconButton(onClick = { if (!viewModel.goUp()) onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    Box {
                        TextButton(onClick = { branchMenuOpen = true }) {
                            Text(state.ref ?: "默认分支", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(
                            expanded = branchMenuOpen,
                            onDismissRequest = { branchMenuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("默认分支") },
                                onClick = {
                                    branchMenuOpen = false
                                    viewModel.selectRef(null)
                                },
                            )
                            (state.branches as? UiState.Ready)?.value?.forEach { branch ->
                                DropdownMenuItem(
                                    text = { Text(branch.name) },
                                    onClick = {
                                        branchMenuOpen = false
                                        viewModel.selectRef(branch.name)
                                    },
                                )
                            }
                        }
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
    ) { padding ->
        val file = state.file
        if (file != null) {
            FileView(
                state = file,
                modifier = Modifier.padding(padding),
                onRetry = { state.filePath?.let(viewModel::openFile) },
            )
        } else {
            DirectoryView(
                state = state,
                modifier = Modifier.padding(padding),
                onRetry = viewModel::refresh,
                onOpen = viewModel::open,
            )
        }
    }
}

@Composable
private fun DirectoryView(
    state: CodeBrowserUiState,
    modifier: Modifier,
    onRetry: () -> Unit,
    onOpen: (TreeEntry) -> Unit,
) {
    AsyncContent(state = state.directory, modifier = modifier, onRetry = onRetry) { content ->
        val entries = content.entries.sortedWith(
            compareByDescending<TreeEntry> { it.isDirectory }.thenBy { it.name.lowercase() },
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.path.isNotEmpty()) {
                item {
                    Text(
                        state.path,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = CnbMono,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (entries.isEmpty()) {
                item { EmptyBox("这个目录是空的。") }
            }
            items(entries, key = { it.path }) { entry ->
                EntryRow(entry = entry, onClick = { onOpen(entry) })
            }
            val readme = state.readme
            if (readme != null) {
                item { SectionHeading("README") }
                item {
                    InlineAsyncContent(state = readme, onRetry = onRetry) { file ->
                        ReadmeCard(file)
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryRow(entry: TreeEntry, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                entry.name,
                style = MaterialTheme.typography.bodyLarge,
                fontFamily = CnbMono,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            StatusChip(if (entry.isDirectory) "目录" else "文件")
        }
    }
}

@Composable
private fun ReadmeCard(file: RepoFile) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                file.text != null -> MarkdownContent(file.text)
                else -> Text(
                    file.unsupportedReason ?: "这个 README 暂时看不了。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (file.truncated) TruncationNotice()
        }
    }
}

@Composable
private fun FileView(state: UiState<RepoFile>, modifier: Modifier, onRetry: () -> Unit) {
    AsyncContent(state = state, modifier = modifier, onRetry = onRetry) { file ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                file.path,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = CnbMono,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when {
                file.text == null -> EmptyBox(file.unsupportedReason ?: "这个文件暂时看不了。")
                file.path.endsWith(".md", ignoreCase = true) -> MarkdownContent(file.text)
                else -> SelectionContainer {
                    Text(
                        file.text,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = CnbMono,
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                    )
                }
            }
            if (file.truncated) TruncationNotice()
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
