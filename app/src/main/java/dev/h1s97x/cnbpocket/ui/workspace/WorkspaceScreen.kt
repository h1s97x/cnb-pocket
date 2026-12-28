package dev.h1s97x.cnbpocket.ui.workspace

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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.api.generated.models.DtoWorkspaceInfo
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.repo.WorkspaceRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class WorkspaceViewModel(
    private val session: CnbSession,
    private val repo: WorkspaceRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _state = MutableStateFlow<UiState<List<DtoWorkspaceInfo>>>(UiState.Loading)
    val state = _state.asStateFlow()
    private val _action = MutableStateFlow<String?>(null)
    val action = _action.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = UiState.Loading
        requests.execute(
            block = { repo.list(session).list.orEmpty() },
            onResult = { _state.value = it.toUiState() },
        )
    }

    fun start(repoPath: String) {
        requests.execute(
            block = { this.repo.start(session, repoPath.trim(), null) },
            onResult = { result ->
                _action.value = result.fold(
                    onSuccess = { "已发起云原生开发环境：${it.sn.orEmpty()}" },
                    onFailure = { it.message ?: "启动失败" },
                )
                refresh()
            },
        )
    }

    fun stop(sn: String) {
        requests.execute(
            block = { repo.stop(session, sn) },
            onResult = { result ->
                _action.value = result.fold(onSuccess = { "已关闭 $sn" }, onFailure = { it.message ?: "关闭失败" })
                refresh()
            },
        )
    }

    fun delete(sn: String) {
        requests.execute(
            block = { repo.delete(session, sn) },
            onResult = { result ->
                _action.value = result.fold(onSuccess = { "已删除 $sn" }, onFailure = { it.message ?: "删除失败" })
                refresh()
            },
        )
    }

    fun openWebIde(repoPath: String, sn: String, onOpen: (String) -> Unit) {
        requests.execute(
            block = { repo.detail(session, repoPath, sn) },
            onResult = { result ->
                result.onSuccess { detail ->
                    listOfNotNull(detail.webide, detail.codebuddyweb, detail.jumpUrl).firstOrNull()
                        ?.let(onOpen)
                }
            },
        )
    }

    fun clearAction() {
        _action.value = null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkspaceScreen(
    session: CnbSession,
    workspaces: WorkspaceRepository,
    onBack: () -> Unit,
    viewModel: WorkspaceViewModel = viewModel(factory = viewModelFactory {
        initializer { WorkspaceViewModel(session, workspaces) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    var repoInput by rememberSaveable { mutableStateOf("") }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("云原生开发环境", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = repoInput,
                onValueChange = { repoInput = it },
                label = { Text("仓库路径（group/repo）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { if (repoInput.isNotBlank()) viewModel.start(repoInput) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("启动开发环境") }
            if (action != null) {
                Text(action.orEmpty(), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = viewModel::clearAction) { Text("知道了") }
            }
            AsyncContent(state = state, modifier = Modifier.fillMaxWidth(), onRetry = viewModel::refresh) { list ->
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (list.isEmpty()) item { Text("暂无云原生开发环境") }
                    items(list, key = { it.sn ?: it.pipelineId ?: it.slug.orEmpty() }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.slug.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("状态：${item.status.orEmpty()} · 分支：${item.branch.orEmpty()}")
                                Text("SN：${item.sn.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                                Column(horizontalAlignment = androidx.compose.ui.Alignment.Start) {
                                    TextButton(onClick = {
                                        val path = item.slug.orEmpty()
                                        val sn = item.sn.orEmpty()
                                        if (path.isNotBlank() && sn.isNotBlank()) {
                                            viewModel.openWebIde(path, sn) { runCatching { uriHandler.openUri(it) } }
                                        }
                                    }) { Text("打开 WebIDE") }
                                    TextButton(onClick = { item.sn?.let(viewModel::stop) }) { Text("关闭") }
                                    TextButton(onClick = { item.sn?.let(viewModel::delete) }) { Text("删除") }
                                }
                            }
                        }
                    }
                    item { TextButton(onClick = viewModel::refresh) { Text("刷新") } }
                }
            }
        }
    }
}
