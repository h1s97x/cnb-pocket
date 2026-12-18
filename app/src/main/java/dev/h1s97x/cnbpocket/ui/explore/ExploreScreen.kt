package dev.h1s97x.cnbpocket.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.repo.FeedRepository
import dev.h1s97x.cnbpocket.data.repo.PUBLIC_EXAMPLES
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.ErrorText
import dev.h1s97x.cnbpocket.ui.components.RepoCardItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GuestExploreScreen(
    onOpenPage: (String, String) -> Unit,
    onOpenExample: (String) -> Unit,
    onSignIn: () -> Unit,
) {
    var link by rememberSaveable { mutableStateOf("") }
    var linkError by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("探索", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold) },
            actions = { TextButton(onClick = onSignIn) { Text("登录") } },
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize().imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("公开项目，随手探索", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "先看看，再决定是否登录。公开仓库的 README 可以直接原生阅读，更多内容可在 CNB 网页查看。",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "公开示例（原生阅读）",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
            )
            PUBLIC_EXAMPLES.forEach { example ->
                PublicEntry(example.title, example.description) { onOpenExample(example.repoPath) }
            }
            Text(
                "更多官方网页",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
            )
            PublicEntry("热门公开项目", "浏览 CNB 发现页的真实榜单与项目") {
                onOpenPage("https://cnb.cool/explore", "热门公开项目")
            }
            PublicEntry("官方示例网页", "查看官方示例的完整页面与目录") {
                onOpenPage("https://cnb.cool/examples/showcase", "官方示例")
            }
            PublicEntry("构建插件网页", "查看插件市场的代码与使用文档") {
                onOpenPage("https://cnb.cool/cnb/plugins/market", "构建插件")
            }
            OutlinedTextField(
                value = link,
                onValueChange = { link = it; linkError = null },
                label = { Text("CNB 公开链接") },
                supportingText = { Text(linkError ?: "粘贴公开仓库或文档的完整 https 链接") },
                isError = linkError != null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val url = link.trim()
                    if (isPublicWebUrl(url)) {
                        onOpenPage(url, "公开网页")
                    } else {
                        linkError = "请输入 cnb.cool 或 docs.cnb.cool 的完整 https 链接"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("打开链接") }
            Text(
                "公开网页与公开示例都不使用应用访问令牌。个人仓库、关注动态和原生热榜需要登录。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = { onOpenPage("https://docs.cnb.cool/zh/", "CNB 文档") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("CNB 使用文档") }
        }
    }
}

@Composable
private fun PublicEntry(title: String, description: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
    session: CnbSession,
    feed: FeedRepository,
    onOpenRepo: (String) -> Unit,
    viewModel: ExploreViewModel = viewModel(factory = viewModelFactory {
        initializer { ExploreViewModel(session, feed) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "探索",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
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
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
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
            }
            when (val languages = state.languages) {
                is UiState.Failed -> item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "语言筛选加载失败",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = viewModel::retryLanguages) { Text("重试") }
                    }
                }
                UiState.Loading -> item {
                    Text(
                        "正在加载语言…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                is UiState.Ready -> if (languages.value.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = state.language == null,
                                    onClick = { viewModel.selectLanguage(null) },
                                    label = { Text("全部") },
                                )
                            }
                            items(languages.value) { language ->
                                FilterChip(
                                    selected = state.language == language,
                                    onClick = { viewModel.selectLanguage(language) },
                                    label = { Text(language) },
                                )
                            }
                        }
                    }
                }
            }
            when (val ranks = state.ranks) {
                is UiState.Failed -> item {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ErrorText(ranks.error)
                        TextButton(onClick = viewModel::refresh) { Text("重试") }
                    }
                }
                UiState.Loading -> item {
                    AsyncContent(state = ranks, modifier = Modifier.fillMaxWidth().height(120.dp)) {}
                }
                is UiState.Ready -> {
                    ranks.value.updatedAt?.takeIf { it.isNotBlank() }?.let { updatedAt ->
                        item {
                            Text(
                                "榜单更新时间：$updatedAt",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (ranks.value.rankList.isEmpty()) {
                        item {
                            Text(
                                when {
                                    state.language != null -> "${state.language} 暂无热榜仓库。"
                                    state.period == FeedRepository.RankPeriod.DAILY -> "今日暂无热榜仓库。"
                                    else -> "本周暂无热榜仓库。"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp),
                            )
                        }
                    } else {
                        itemsIndexed(
                            ranks.value.rankList,
                            key = { _, repo -> repo.path },
                        ) { index, repo ->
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
