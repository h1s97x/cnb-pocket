package dev.h1s97x.cnbpocket.ui.repository

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.api.generated.models.ApiCommit
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.repo.GeneratedPlatformRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class GitCommitsViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val platform: GeneratedPlatformRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _state = MutableStateFlow<UiState<List<ApiCommit>>>(UiState.Loading)
    val state = _state.asStateFlow()
    private val _detail = MutableStateFlow<String?>(null)
    val detail = _detail.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = UiState.Loading
        requests.execute(
            block = { platform.commits(session, repoPath) },
            onResult = { _state.value = it.toUiState() },
        )
    }

    fun showStatuses(sha: String) {
        requests.execute(
            block = { platform.commitStatuses(session, repoPath, sha) },
            onResult = { result ->
                _detail.value = result.fold(
                    onSuccess = { statuses ->
                        if (statuses.isEmpty()) "提交 $sha 暂无状态检查"
                        else statuses.joinToString("\n") { "${it.context.orEmpty()}: ${it.state.orEmpty()}" }
                    },
                    onFailure = { it.message ?: "读取状态失败" },
                )
            },
        )
    }

    fun clearDetail() {
        _detail.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GitCommitsScreen(
    session: CnbSession,
    repoPath: String,
    platform: GeneratedPlatformRepository,
    onBack: () -> Unit,
    viewModel: GitCommitsViewModel = viewModel(factory = viewModelFactory {
        initializer { GitCommitsViewModel(session, repoPath, platform) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val detail by viewModel.detail.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("提交记录", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            } },
        )
    }) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            if (detail != null) {
                Text(detail.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(16.dp))
                TextButton(onClick = viewModel::clearDetail) { Text("收起") }
            }
            AsyncContent(state = state, modifier = Modifier.fillMaxWidth(), onRetry = viewModel::refresh) { commits ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (commits.isEmpty()) item { Text("暂无提交") }
                    items(commits, key = { it.sha.orEmpty() }) { commit ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(commit.commit?.message.orEmpty().lineSequence().firstOrNull().orEmpty(), fontWeight = FontWeight.Bold)
                                Text("${commit.author?.username.orEmpty()} · ${commit.sha.orEmpty().take(8)}", style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { commit.sha?.let(viewModel::showStatuses) }) { Text("查看状态检查") }
                            }
                        }
                    }
                    item { TextButton(onClick = viewModel::refresh) { Text("刷新") } }
                }
            }
        }
    }
}

class BuildTriggerViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val platform: GeneratedPlatformRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _status = MutableStateFlow<String?>(null)
    val status = _status.asStateFlow()

    fun start(branch: String) {
        requests.execute(
            block = { platform.startBuild(session, repoPath, branch) },
            onResult = { result ->
                _status.value = result.fold(
                    onSuccess = { "已触发构建：${it.sn ?: it.buildLogUrl.orEmpty()}" },
                    onFailure = { it.message ?: "触发失败" },
                )
            },
        )
    }

    fun stop(sn: String) {
        requests.execute(
            block = { platform.stopBuild(session, repoPath, sn) },
            onResult = { result ->
                _status.value = result.fold(
                    onSuccess = { "已停止构建 $sn" },
                    onFailure = { it.message ?: "停止失败" },
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BuildTriggerScreen(
    session: CnbSession,
    repoPath: String,
    platform: GeneratedPlatformRepository,
    onBack: () -> Unit,
    viewModel: BuildTriggerViewModel = viewModel(factory = viewModelFactory {
        initializer { BuildTriggerViewModel(session, repoPath, platform) }
    }),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    var branch by rememberSaveable { mutableStateOf("main") }
    var sn by rememberSaveable { mutableStateOf("") }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("构建控制", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            } },
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("仓库：$repoPath", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("分支") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { if (branch.isNotBlank()) viewModel.start(branch.trim()) }, modifier = Modifier.fillMaxWidth()) {
                Text("触发构建")
            }
            OutlinedTextField(value = sn, onValueChange = { sn = it }, label = { Text("构建号 SN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { if (sn.isNotBlank()) viewModel.stop(sn.trim()) }, modifier = Modifier.fillMaxWidth()) {
                Text("停止构建")
            }
            status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
