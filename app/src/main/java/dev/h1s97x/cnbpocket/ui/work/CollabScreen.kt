package dev.h1s97x.cnbpocket.ui.work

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.repo.IssueCollabRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CollabState(
    val repoLabels: List<String> = emptyList(),
    val currentLabels: List<String> = emptyList(),
    val assignees: List<String> = emptyList(),
    val status: String? = null,
)

class IssueCollabViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val number: String,
    private val isPull: Boolean,
    private val collab: IssueCollabRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _state = MutableStateFlow<UiState<CollabState>>(UiState.Loading)
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = UiState.Loading
        requests.execute(
            block = {
                val num = number.toIntOrNull() ?: 0
                val repoLabels = collab.repoLabels(session, repoPath).mapNotNull { it.name }
                val currentLabels = if (isPull) collab.pullLabels(session, repoPath, num).mapNotNull { it.name }
                else collab.issueLabels(session, repoPath, num).mapNotNull { it.name }
                val assignees = if (isPull) emptyList()
                else collab.issueAssignees(session, repoPath, number).mapNotNull { it.username }
                CollabState(repoLabels, currentLabels, assignees)
            },
            onResult = { _state.value = it.toUiState() },
        )
    }

    fun toggleLabel(name: String) {
        val current = (_state.value as? UiState.Ready)?.value ?: return
        if (name in current.currentLabels) {
            runAction({ if (isPull) collab.removePullLabel(session, repoPath, number, name)
            else collab.removeIssueLabel(session, repoPath, number.toIntOrNull() ?: 0, name) }, "已移除标签 $name")
        } else {
            runAction({ if (isPull) collab.addPullLabel(session, repoPath, number, name)
            else collab.addIssueLabel(session, repoPath, number.toIntOrNull() ?: 0, name) }, "已添加标签 $name")
        }
    }

    fun addAssignee(username: String) {
        runAction({ collab.addIssueAssignee(session, repoPath, number, username) }, "已指派 $username")
    }

    private fun runAction(block: suspend () -> Any?, success: String) {
        requests.execute(block = {
            try {
                block()
                success
            } catch (error: Throwable) {
                error.message ?: "操作失败"
            }
        }, onResult = { result ->
            _state.value = result.fold(
                onSuccess = { msg ->
                    val current = (_state.value as? UiState.Ready)?.value
                    UiState.Ready(current?.copy(status = msg) ?: CollabState(status = msg))
                },
                onFailure = { UiState.Failed(it as? dev.h1s97x.cnbpocket.core.net.CnbException
                    ?: dev.h1s97x.cnbpocket.core.net.CnbException.InvalidInput(it.message ?: "操作失败")) },
            )
            refresh()
        })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IssueCollabScreen(
    session: CnbSession,
    repoPath: String,
    number: String,
    isPull: Boolean,
    collab: IssueCollabRepository,
    onBack: () -> Unit,
    viewModel: IssueCollabViewModel = viewModel(key = "$repoPath:$number:$isPull", factory = viewModelFactory {
        initializer { IssueCollabViewModel(session, repoPath, number, isPull, collab) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var assignee by rememberSaveable { mutableStateOf("") }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("标签与指派 #$number", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            } },
        )
    }) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            AsyncContent(state = state, modifier = Modifier.fillMaxWidth(), onRetry = viewModel::refresh) { data ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    data.status?.let { item { Text(it, style = MaterialTheme.typography.bodySmall) } }
                    item { Text("标签", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(data.repoLabels.distinct()) { name ->
                        FilterChip(
                            selected = name in data.currentLabels,
                            onClick = { viewModel.toggleLabel(name) },
                            label = { Text(name) },
                        )
                    }
                    if (!isPull) {
                        item { HorizontalDivider() }
                        item { Text("指派", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        items(data.assignees) { Text("@$it") }
                        item {
                            OutlinedTextField(
                                value = assignee,
                                onValueChange = { assignee = it },
                                label = { Text("用户名") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        item {
                            Button(
                                onClick = { if (assignee.isNotBlank()) { viewModel.addAssignee(assignee.trim()); assignee = "" } },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("添加指派") }
                        }
                    }
                    item { TextButton(onClick = viewModel::refresh) { Text("刷新") } }
                }
            }
        }
    }
}

class CreatePullViewModel(
    private val session: CnbSession,
    private val repoPath: String,
    private val collab: IssueCollabRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _status = MutableStateFlow<String?>(null)
    val status = _status.asStateFlow()

    fun submit(title: String, head: String, base: String, body: String, onCreated: () -> Unit) {
        requests.execute(
            block = { collab.createPull(session, repoPath, title.trim(), head.trim(), base.trim(), body.ifBlank { null }) },
            onResult = { result ->
                result.fold(
                    onSuccess = { onCreated() },
                    onFailure = { _status.value = it.message ?: "创建失败" },
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreatePullScreen(
    session: CnbSession,
    repoPath: String,
    collab: IssueCollabRepository,
    onBack: () -> Unit,
    onCreated: () -> Unit,
    viewModel: CreatePullViewModel = viewModel(factory = viewModelFactory {
        initializer { CreatePullViewModel(session, repoPath, collab) }
    }),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    var title by rememberSaveable { mutableStateOf("") }
    var head by rememberSaveable { mutableStateOf("") }
    var base by rememberSaveable { mutableStateOf("main") }
    var body by rememberSaveable { mutableStateOf("") }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("创建 Pull Request", fontWeight = FontWeight.ExtraBold) },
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
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("标题") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = head, onValueChange = { head = it }, label = { Text("源分支 head") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = base, onValueChange = { base = it }, label = { Text("目标分支 base") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("说明") }, minLines = 4, modifier = Modifier.fillMaxWidth())
            status?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = { if (title.isNotBlank() && head.isNotBlank() && base.isNotBlank()) viewModel.submit(title, head, base, body, onCreated) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("创建") }
        }
    }
}
