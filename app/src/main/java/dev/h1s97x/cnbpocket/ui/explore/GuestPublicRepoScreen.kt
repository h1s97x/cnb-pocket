package dev.h1s97x.cnbpocket.ui.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.data.repo.PUBLIC_EXAMPLES
import dev.h1s97x.cnbpocket.data.repo.PublicReadme
import dev.h1s97x.cnbpocket.data.repo.PublicRepoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import dev.h1s97x.cnbpocket.ui.components.ErrorText
import dev.h1s97x.cnbpocket.ui.components.LazyMarkdownContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class GuestPublicRepoViewModel(
    private val repoPath: String,
    private val publicRepos: PublicRepoRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _state = MutableStateFlow<UiState<PublicReadme>>(UiState.Loading)
    val state = _state.asStateFlow()

    init {
        retry()
    }

    fun retry() {
        _state.value = UiState.Loading
        requests.execute(
            block = { publicRepos.readme(repoPath) },
            onResult = { _state.value = it.toUiState() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GuestPublicRepoScreen(
    repoPath: String,
    publicRepos: PublicRepoRepository,
    onBack: () -> Unit,
    onOpenPage: (String, String) -> Unit,
    viewModel: GuestPublicRepoViewModel = viewModel(key = repoPath, factory = viewModelFactory {
        initializer { GuestPublicRepoViewModel(repoPath, publicRepos) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val example = PUBLIC_EXAMPLES.firstOrNull { it.repoPath == repoPath }
    Scaffold(topBar = {
        TopAppBar(
            title = {
                Text(
                    example?.title ?: "公开示例",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
            actions = {
                TextButton(onClick = {
                    onOpenPage("https://cnb.cool/$repoPath", example?.title ?: "公开仓库")
                }) { Text("网页") }
            },
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "公开仓库 ${example?.repoPath ?: repoPath} 的 README，原生阅读，不携带登录凭据。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            when (val current = state) {
                is UiState.Loading -> AsyncContent(state = current, modifier = Modifier.fillMaxWidth().height(160.dp)) {}
                is UiState.Failed -> Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ErrorText(current.error)
                    TextButton(onClick = viewModel::retry) { Text("重试") }
                }
                is UiState.Ready -> {
                    if (current.value.truncated) {
                        Text(
                            "README 较长，只显示前面部分；完整内容可在网页查看。",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LazyMarkdownContent(
                        markdown = current.value.text,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        fileTruncated = current.value.truncated,
                    )
                }
            }
        }
    }
}
