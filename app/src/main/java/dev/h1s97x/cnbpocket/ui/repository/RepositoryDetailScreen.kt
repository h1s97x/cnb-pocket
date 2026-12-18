package dev.h1s97x.cnbpocket.ui.repository

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.ErrorText
import dev.h1s97x.cnbpocket.ui.components.InlineAsyncContent
import dev.h1s97x.cnbpocket.ui.components.LabelFlow
import dev.h1s97x.cnbpocket.ui.components.ReadmeContent
import dev.h1s97x.cnbpocket.ui.components.repositoryFileBaseUrl

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepositoryOverviewContent(
    session: CnbSession,
    repoPath: String,
    state: RepositoryUiState,
    onRefreshRepository: () -> Unit,
    onRefreshReadme: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRepoPath: ((path: String, isDirectory: Boolean) -> Unit)? = null,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(repoPath, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        InlineAsyncContent(state.repository, onRetry = onRefreshRepository) { repo ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    listOfNotNull(
                        if (repo.isPrivate) "私有仓库" else "公开仓库",
                        repo.language?.takeIf { it.isNotBlank() },
                        repo.license?.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                repo.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge)
                }
                LabelFlow(
                    labels = repo.topics?.split(',', ' ', '\n')
                        ?.map { it.trim() }?.filter { it.isNotBlank() }?.distinct()
                        ?.map { dev.h1s97x.cnbpocket.data.model.Label(name = it) }.orEmpty(),
                )
                Text(
                    "Star ${repo.starCount} · Fork ${repo.forkCount} · 未关闭 Issue ${repo.openIssueCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "更新 ${repo.lastUpdatedAt?.displayText() ?: repo.updatedAt?.take(10) ?: "—"}" +
                        (repo.lastUpdateUsername?.let { " · @$it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state.refreshingRepository) Text("正在刷新仓库信息…", style = MaterialTheme.typography.bodySmall)
        state.repositoryRefreshError?.let {
            Text("仓库信息刷新失败，保留上次内容。", style = MaterialTheme.typography.bodySmall)
            ErrorText(it)
            TextButton(onClick = onRefreshRepository) { Text("重试仓库信息") }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("README", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("默认分支", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onRefreshReadme, enabled = !state.refreshingReadme) {
                Text(if (state.refreshingReadme) "正在刷新…" else "刷新 README")
            }
        }
        state.readmeRefreshError?.let {
            Text("README 刷新失败，保留上次内容。", style = MaterialTheme.typography.bodySmall)
            ErrorText(it)
            TextButton(onClick = onRefreshReadme) { Text("重试 README") }
        }
        InlineAsyncContent(state.readme, onRetry = onRefreshReadme) { readme ->
            val file = readme.file
            if (file == null) {
                Text("默认分支的根目录没有 README，可进入代码与文件继续浏览。", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(file.path, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ReadmeContent(
                    file,
                    baseUrl = repositoryFileBaseUrl(session.host.webBase, repoPath, null, file.path),
                    documentPath = file.path,
                    onOpenRepoPath = onOpenRepoPath,
                    showToc = true,
                )
            }
        }
    }
}
