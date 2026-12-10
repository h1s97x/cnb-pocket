package dev.h1s97x.cnbpocket.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.LoadMoreRow
import dev.h1s97x.cnbpocket.ui.components.RepoCardItem

/**
 * 首页两个 Tab：「我的」按拥有/参与/Star 看仓库，「热榜」看别人在做什么。
 * 顶部铃铛进入聚合动态，仓库与 Issue/PR 都走原生页面。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    session: CnbSession,
    feed: FeedRepository,
    auth: AuthRepository,
    onOpenSettings: () -> Unit,
    onOpenRepo: (String) -> Unit,
    onOpenActivity: () -> Unit,
    onOpenMyIssues: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = viewModelFactory {
        initializer { HomeViewModel(session, auth, feed) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        state.account?.displayName
                            ?: state.account?.username
                            ?: auth.host.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                },
                actions = {
                    TextButton(onClick = onOpenMyIssues) { Text("我的 Issue") }
                    IconButton(onClick = onOpenActivity) {
                        Icon(Icons.Default.Notifications, contentDescription = "动态")
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "刷新")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxWidth(),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                SegmentedButton(
                    selected = state.tab == HomeTab.MINE,
                    onClick = { viewModel.selectTab(HomeTab.MINE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text("我的仓库", fontWeight = FontWeight.Bold)
                }
                SegmentedButton(
                    selected = state.tab == HomeTab.RANK,
                    onClick = { viewModel.selectTab(HomeTab.RANK) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text("热榜", fontWeight = FontWeight.Bold)
                }
            }

            when (state.tab) {
                HomeTab.MINE -> Column {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        RepoScope.entries.forEachIndexed { index, scope ->
                            SegmentedButton(
                                selected = state.scope == scope,
                                onClick = { viewModel.selectScope(scope) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = RepoScope.entries.size,
                                ),
                            ) { Text(scope.label) }
                        }
                    }
                    if (state.scope == RepoScope.STAR) {
                        Text(
                            "Star 列表没有搜索接口，这里按收藏顺序展示。",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    } else {
                        OutlinedTextField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            label = { Text("搜索仓库名") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    AsyncContent(
                        state = state.repos,
                        onRetry = viewModel::refresh,
                    ) { repos ->
                        if (repos.isEmpty()) {
                            Text(
                                if (state.query.isBlank()) "这个令牌看不到任何仓库。" else "没有匹配的仓库。",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(24.dp),
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(repos, key = { it.path }) { repo ->
                                    RepoCardItem(
                                        repo = repo,
                                        onClick = { onOpenRepo(repo.path) },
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

                HomeTab.RANK -> Column {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        SegmentedButton(
                            selected = state.period == FeedRepository.RankPeriod.DAILY,
                            onClick = { viewModel.selectPeriod(FeedRepository.RankPeriod.DAILY) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) { Text("今日") }
                        SegmentedButton(
                            selected = state.period == FeedRepository.RankPeriod.WEEKLY,
                            onClick = { viewModel.selectPeriod(FeedRepository.RankPeriod.WEEKLY) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) { Text("本周") }
                    }
                    AsyncContent(
                        state = state.ranks,
                        onRetry = viewModel::refresh,
                    ) { rank ->
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 12.dp,
                                end = 16.dp,
                                bottom = 16.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(rank.rankList, key = { _, repo -> repo.path }) { index, repo ->
                                RepoCardItem(
                                    repo = repo,
                                    rank = index + 1,
                                    updatedAt = repo.lastUpdatedAt,
                                    onClick = { onOpenRepo(repo.path) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
