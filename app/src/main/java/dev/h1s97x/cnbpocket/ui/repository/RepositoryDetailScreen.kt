package dev.h1s97x.cnbpocket.ui.repository

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.repo.RepoRepository
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.DetailCard
import dev.h1s97x.cnbpocket.ui.components.LabelFlow
import dev.h1s97x.cnbpocket.ui.components.StatusChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepositoryDetailScreen(
    session: CnbSession,
    repoPath: String,
    repositories: RepoRepository,
    onBack: () -> Unit,
    onOpenIssues: () -> Unit,
    onOpenPulls: () -> Unit,
    onOpenBuilds: () -> Unit,
    onOpenReleases: () -> Unit,
    onOpenCode: () -> Unit,
    viewModel: RepositoryDetailViewModel = viewModel(factory = viewModelFactory {
        initializer { RepositoryDetailViewModel(session, repoPath, repositories) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        repoPath.substringAfterLast('/'),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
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
            state = state.repository,
            modifier = Modifier.padding(padding),
            onRetry = viewModel::refresh,
        ) { repo ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DetailCard {
                    Text(
                        repoPath,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusChip(if (repo.isPrivate) "私有" else "公开")
                        repo.language?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.labelLarge)
                        }
                        repo.license?.takeIf { it.isNotBlank() }?.let {
                            Text(it, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    repo.description?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodyLarge)
                    }
                    LabelFlow(
                        labels = repo.topics?.split(',', ' ', '\n')
                            ?.map { it.trim() }
                            ?.filter { it.isNotBlank() }
                            ?.distinct()
                            ?.map { dev.h1s97x.cnbpocket.data.model.Label(name = it) }
                            .orEmpty(),
                    )
                    Text(
                        "更新 ${repo.lastUpdatedAt?.displayText() ?: repo.updatedAt?.take(10) ?: "—"}" +
                            (repo.lastUpdateUsername?.let { " · @$it" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatItem("Star", repo.starCount.toString(), Modifier.weight(1f))
                    StatItem("Fork", repo.forkCount.toString(), Modifier.weight(1f))
                    StatItem("Issue", repo.openIssueCount.toString(), Modifier.weight(1f))
                }

                ActionCard(
                    title = "代码与文件",
                    subtitle = "浏览分支、目录、README 与文件内容",
                    onClick = onOpenCode,
                )

                ActionCard(
                    title = "Issues",
                    subtitle = "${repo.openIssueCount} 个未关闭",
                    onClick = onOpenIssues,
                )
                ActionCard(
                    title = "Pull requests",
                    subtitle = "${repo.openPullRequestCount} 个未合并",
                    onClick = onOpenPulls,
                )
                ActionCard(
                    title = "构建与流水线",
                    subtitle = "查看历史、状态和阶段日志",
                    onClick = onOpenBuilds,
                )

                ActionCard(
                    title = "Releases",
                    subtitle = "浏览版本、说明与附件",
                    onClick = onOpenReleases,
                )

                repo.webUrl?.let { url ->
                    TextButton(
                        onClick = { browser.openUri(url) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("在浏览器中打开", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
