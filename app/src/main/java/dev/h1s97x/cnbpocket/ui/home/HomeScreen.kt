package dev.h1s97x.cnbpocket.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.core.store.RecentRepo
import dev.h1s97x.cnbpocket.core.store.RecentRepoStore
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.ErrorText
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.RepoCardItem
import dev.h1s97x.cnbpocket.ui.components.TopBarTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    session: CnbSession,
    feed: FeedRepository,
    auth: AuthRepository,
    onOpenRepo: (String) -> Unit,
    username: String? = null,
    recentRepos: RecentRepoStore? = null,
    viewModel: HomeViewModel = viewModel(factory = viewModelFactory {
        initializer { HomeViewModel(session, auth, feed) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var recent by remember(session.host.id, username) { mutableStateOf(emptyList<RecentRepo>()) }
    LifecycleResumeEffect(session.generation, username, recentRepos) {
        recent = if (username != null && recentRepos != null) {
            recentRepos.list(session.host.id, username)
        } else {
            emptyList()
        }
        onPauseOrDispose {}
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    TopBarTitle("仓库", state.account?.displayName ?: auth.username() ?: auth.host.label)
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.accountError != null || (state.accountLoading && state.account == null)) {
                item(key = "account") {
                    HomeAccountStatus(state = state, onRetry = viewModel::loadAccount)
                }
            }
            if (username != null && state.scope == RepoScope.OWNER && state.query.isBlank() && recent.isNotEmpty()) {
                item(key = "recent") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            "最近访问",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        recent.take(5).forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth().clickable(
                                    role = Role.Button,
                                    onClick = { onOpenRepo(entry.repo) },
                                ),
                            ) {
                                Text(
                                    entry.repo,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
            item(key = "scope") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    RepoScope.entries.forEachIndexed { index, scope ->
                        SegmentedButton(
                            selected = state.scope == scope,
                            onClick = { viewModel.selectScope(scope) },
                            shape = SegmentedButtonDefaults.itemShape(index, RepoScope.entries.size),
                        ) { Text(scope.label) }
                    }
                }
            }
            item(key = "query") {
                if (state.scope == RepoScope.STAR) {
                    Text(
                        "Star 列表没有搜索接口，这里按收藏顺序展示。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                } else {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = viewModel::onQueryChange,
                        label = { Text("搜索仓库名") },
                        trailingIcon = {
                            if (state.query.isNotEmpty()) {
                                TextButton(onClick = { viewModel.onQueryChange("") }) { Text("清空搜索") }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                }
            }
            if (state.refreshing) {
                item(key = "refreshing") {
                    Text(
                        "正在刷新仓库…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            state.refreshError?.let { error ->
                item(key = "refresh-error") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Text("刷新失败，仍显示上次成功的仓库。", style = MaterialTheme.typography.bodyMedium)
                        ErrorText(error)
                        TextButton(onClick = viewModel::refresh) { Text("重试刷新") }
                    }
                }
            }
            when (val repos = state.repos) {
                is UiState.Ready -> {
                    if (repos.value.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                when {
                                    state.query.isNotBlank() -> "没有匹配“${state.query.trim()}”的仓库，试试其他名称或清空搜索。"
                                    state.scope == RepoScope.STAR -> "还没有已 Star 的仓库。"
                                    state.scope == RepoScope.GUEST -> "当前账号下没有可见的参与仓库。"
                                    else -> "当前账号下没有可见的自有仓库。"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    } else {
                        items(repos.value, key = { "repo:${it.path}" }) { repo ->
                            RepoCardItem(
                                repo = repo,
                                onClick = { onOpenRepo(repo.path) },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                        if (!state.refreshing) {
                            item(key = "more") {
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
                is UiState.Failed -> item(key = "status") {
                    Column(Modifier.fillMaxWidth().padding(24.dp)) {
                        ErrorText(repos.error)
                        TextButton(onClick = viewModel::refresh) { Text("重试") }
                    }
                }
                UiState.Loading -> item(key = "status") {
                    AsyncContent(state = repos, modifier = Modifier.fillMaxWidth().height(120.dp)) {}
                }
            }
        }
    }
}

@Composable
internal fun HomeAccountStatus(state: HomeUiState, onRetry: () -> Unit) {
    val error = state.accountError
    if (error != null) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("账号信息加载失败", style = MaterialTheme.typography.titleSmall)
            ErrorText(error)
            TextButton(onClick = onRetry) { Text("重试账号信息") }
        }
    } else if (state.accountLoading && state.account == null) {
        Text(
            "正在加载账号信息…",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}
