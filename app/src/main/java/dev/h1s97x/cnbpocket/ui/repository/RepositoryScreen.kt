package dev.h1s97x.cnbpocket.ui.repository

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.ReadingPositionStore
import dev.h1s97x.cnbpocket.core.model.RepoReadme
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.code.CodeBrowserContent
import dev.h1s97x.cnbpocket.ui.code.CodeBrowserViewModel
import dev.h1s97x.cnbpocket.ui.components.TopBarTitle
import dev.h1s97x.cnbpocket.ui.work.WorkListContent
import dev.h1s97x.cnbpocket.ui.work.WorkListViewModel
import dev.h1s97x.cnbpocket.ui.work.WorkType

enum class RepositoryTab(val label: String) {
    OVERVIEW("概览"),
    CODE("代码"),
    ISSUES("Issues"),
    PULLS("PR"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepositoryScreen(
    session: CnbSession,
    repoPath: String,
    repositories: RepoRepository,
    onBack: () -> Unit,
    onOpenBuilds: () -> Unit,
    onOpenReleases: () -> Unit,
    onOpenWorkDetail: (WorkType, String) -> Unit,
    onCreateIssue: () -> Unit,
    onCreatePull: (() -> Unit)? = null,
    onOpenCommits: (() -> Unit)? = null,
    onOpenBuildControl: (() -> Unit)? = null,
    initialTab: RepositoryTab = RepositoryTab.OVERVIEW,
    refresh: Boolean = false,
    onRefreshConsumed: () -> Unit = {},
    username: String? = null,
    readingPositions: ReadingPositionStore? = null,
) {
    val overviewVm: RepositoryDetailViewModel = viewModel(factory = viewModelFactory {
        initializer { RepositoryDetailViewModel(session, repoPath, repositories) }
    })
    val overviewState by overviewVm.state.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current
    var selectedTab by rememberSaveable(repoPath) { mutableStateOf(initialTab) }
    var pendingCodeLink by remember(repoPath) { mutableStateOf<PendingCodeLink?>(null) }
    var moreOpen by remember { mutableStateOf(false) }
    val webUrl = (overviewState.repository as? UiState.Ready)?.value?.webUrl
    val stateHolder = rememberSaveableStateHolder()

    val initialReadme: RepoReadme? = (overviewState.readme as? UiState.Ready)?.value
    val codeVm: CodeBrowserViewModel? = if (selectedTab == RepositoryTab.CODE) {
        viewModel(key = "code", factory = viewModelFactory {
            initializer { CodeBrowserViewModel(session, repoPath, repositories, initialReadme) }
        })
    } else {
        null
    }
    val issuesVm: WorkListViewModel? = if (selectedTab == RepositoryTab.ISSUES) {
        viewModel(key = "work-issues", factory = viewModelFactory {
            initializer { WorkListViewModel(session, repoPath, WorkType.ISSUE, repositories) }
        })
    } else {
        null
    }
    val pullsVm: WorkListViewModel? = if (selectedTab == RepositoryTab.PULLS) {
        viewModel(key = "work-pulls", factory = viewModelFactory {
            initializer { WorkListViewModel(session, repoPath, WorkType.PULL, repositories) }
        })
    } else {
        null
    }

    fun leaveTab() {
        pendingCodeLink = null
        if (selectedTab == RepositoryTab.OVERVIEW) {
            onBack()
        } else if (selectedTab != RepositoryTab.CODE || codeVm?.goUp() != true) {
            selectedTab = RepositoryTab.OVERVIEW
        }
    }

    BackHandler(enabled = selectedTab != RepositoryTab.OVERVIEW) { leaveTab() }
    LaunchedEffect(refresh, selectedTab) {
        if (refresh && selectedTab != RepositoryTab.ISSUES) onRefreshConsumed()
    }
    LaunchedEffect(selectedTab, codeVm, pendingCodeLink) {
        val pending = pendingCodeLink
        if (selectedTab == RepositoryTab.CODE && codeVm != null && pending != null) {
            pendingCodeLink = null
            codeVm.openLinkInRef(null, pending.path, pending.isDirectory)
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { TopBarTitle(repoPath.substringAfterLast('/'), selectedTab.label) },
                    navigationIcon = {
                        IconButton(onClick = { leaveTab() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        if (selectedTab == RepositoryTab.OVERVIEW) {
                            IconButton(onClick = overviewVm::refresh) {
                                Icon(Icons.Default.Refresh, contentDescription = "刷新")
                            }
                        }
                        Box {
                            IconButton(onClick = { moreOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "更多")
                            }
                            DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("构建与流水线") },
                                    onClick = { moreOpen = false; onOpenBuilds() },
                                )
                                DropdownMenuItem(
                                    text = { Text("Releases") },
                                    onClick = { moreOpen = false; onOpenReleases() },
                                )
                                if (onCreatePull != null) {
                                    DropdownMenuItem(
                                        text = { Text("创建 Pull Request") },
                                        onClick = { moreOpen = false; onCreatePull() },
                                    )
                                }
                                if (onOpenCommits != null) {
                                    DropdownMenuItem(
                                        text = { Text("提交记录") },
                                        onClick = { moreOpen = false; onOpenCommits() },
                                    )
                                }
                                if (onOpenBuildControl != null) {
                                    DropdownMenuItem(
                                        text = { Text("构建控制（触发/停止）") },
                                        onClick = { moreOpen = false; onOpenBuildControl() },
                                    )
                                }
                                if (webUrl != null) {
                                    DropdownMenuItem(
                                        text = { Text("在浏览器中打开") },
                                        onClick = { moreOpen = false; browser.openUri(webUrl) },
                                    )
                                }
                            }
                        }
                    },
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    edgePadding = 0.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) },
                ) {
                    RepositoryTab.entries.forEach { tab ->
                        Tab(
                            selected = tab == selectedTab,
                            onClick = { pendingCodeLink = null; selectedTab = tab },
                            text = { Text(tab.label, maxLines = 1) },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (selectedTab == RepositoryTab.OVERVIEW) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TextButton(onClick = onOpenBuilds) { Text("构建流水线") }
                        TextButton(onClick = onOpenReleases) { Text("版本发布") }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            stateHolder.SaveableStateProvider(selectedTab.name) {
                when (val tab = selectedTab) {
                    RepositoryTab.OVERVIEW -> RepositoryOverviewContent(
                        session = session,
                        repoPath = repoPath,
                        state = overviewState,
                        onRefreshRepository = overviewVm::refreshRepository,
                        onRefreshReadme = overviewVm::refreshReadme,
                        modifier = Modifier.fillMaxSize(),
                        onOpenRepoPath = { path, isDirectory ->
                            pendingCodeLink = PendingCodeLink(path, isDirectory)
                            selectedTab = RepositoryTab.CODE
                        },
                    )
                    RepositoryTab.CODE -> if (codeVm != null) {
                        CodeBrowserContent(
                            session = session,
                            repoPath = repoPath,
                            viewModel = codeVm,
                            modifier = Modifier.fillMaxSize(),
                            username = username,
                            readingPositions = readingPositions,
                        )
                    }
                    RepositoryTab.ISSUES -> if (issuesVm != null) {
                        WorkListContent(
                            type = WorkType.ISSUE,
                            viewModel = issuesVm,
                            onOpenDetail = { onOpenWorkDetail(WorkType.ISSUE, it) },
                            onCreateIssue = onCreateIssue,
                            refresh = refresh,
                            onRefreshConsumed = onRefreshConsumed,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    RepositoryTab.PULLS -> if (pullsVm != null) {
                        WorkListContent(
                            type = WorkType.PULL,
                            viewModel = pullsVm,
                            onOpenDetail = { onOpenWorkDetail(WorkType.PULL, it) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

private data class PendingCodeLink(val path: String, val isDirectory: Boolean)
