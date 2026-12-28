package dev.h1s97x.cnbpocket.ui.org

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
import dev.h1s97x.cnbpocket.data.repo.GeneratedAdminRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class AdminViewModel(
    private val session: CnbSession,
    private val admin: GeneratedAdminRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _status = MutableStateFlow<String?>(null)
    val status = _status.asStateFlow()
    private val _protections = MutableStateFlow<List<String>>(emptyList())
    val protections = _protections.asStateFlow()

    fun loadProtections(repo: String) {
        requests.execute(
            block = { admin.branchProtections(session, repo).mapNotNull { "${it.id.orEmpty()} · ${it.rule.orEmpty()} · 状态检查=${it.requiredStatusChecks == true}" } },
            onResult = { result -> _status.value = result.exceptionOrNull()?.message; _protections.value = result.getOrDefault(emptyList()) },
        )
    }

    fun addProtection(repo: String, rule: String, statusChecks: Boolean) =
        run({ admin.addBranchProtection(session, repo, rule, statusChecks) }, "已添加分支保护 $rule") { loadProtections(repo) }

    fun deleteProtection(repo: String, id: String) =
        run({ admin.deleteBranchProtection(session, repo, id) }, "已删除分支保护 $id") { loadProtections(repo) }

    fun addMember(group: String, username: String, accessLevel: String) =
        run({ admin.addGroupMember(session, group, username, accessLevel) }, "已添加成员 $username")

    fun removeMember(group: String, username: String) =
        run({ admin.removeGroupMember(session, group, username) }, "已移除成员 $username")

    fun deletePackage(slug: String, type: String, name: String) =
        run({ admin.deletePackage(session, slug, type, name) }, "已删除制品 $name")

    fun deleteRegistry(registry: String) =
        run({ admin.deleteRegistry(session, registry) }, "已删除制品库 $registry")

    fun uploadBadge(repo: String, key: String, message: String, sha: String) =
        run({ admin.uploadBadge(session, repo, key, message, sha) }, "已上传徽章 $key")

    fun setRunnerActive(slug: String, runnerId: String, active: Boolean) =
        run({ admin.setRunnerActive(session, slug, runnerId, active) }, "已${if (active) "启用" else "停用"} Runner $runnerId")

    fun createMission(slug: String, name: String) =
        run({ admin.createMission(session, slug, name) }, "已创建任务集 $name")

    fun deleteMission(mission: String) =
        run({ admin.deleteMission(session, mission) }, "已删除任务集 $mission")

    private fun run(block: suspend () -> Any?, success: String, after: () -> Unit = {}) {
        requests.execute(block = {
            try {
                block()
                success
            } catch (error: Throwable) {
                error.message ?: "操作失败"
            }
        }, onResult = { result -> _status.value = result.getOrNull(); after() })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminScreen(
    session: CnbSession,
    admin: GeneratedAdminRepository,
    onBack: () -> Unit,
    viewModel: AdminViewModel = viewModel(factory = viewModelFactory {
        initializer { AdminViewModel(session, admin) }
    }),
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val protections by viewModel.protections.collectAsStateWithLifecycle()
    var repo by rememberSaveable { mutableStateOf("") }
    var rule by rememberSaveable { mutableStateOf("main") }
    var username by rememberSaveable { mutableStateOf("") }
    var accessLevel by rememberSaveable { mutableStateOf("Developer") }
    var pkgType by rememberSaveable { mutableStateOf("docker") }
    var pkgName by rememberSaveable { mutableStateOf("") }
    var badgeKey by rememberSaveable { mutableStateOf("") }
    var badgeMessage by rememberSaveable { mutableStateOf("") }
    var sha by rememberSaveable { mutableStateOf("") }
    var runnerId by rememberSaveable { mutableStateOf("") }
    var mission by rememberSaveable { mutableStateOf("") }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("仓库与组织管理", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            } },
        )
    }) { padding ->
        LazyColumn(
            Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(value = repo, onValueChange = { repo = it }, label = { Text("仓库 / 组织路径") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item { Text("分支保护", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            item {
                OutlinedTextField(value = rule, onValueChange = { rule = it }, label = { Text("规则（如 main）") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                Button(onClick = { if (repo.isNotBlank() && rule.isNotBlank()) viewModel.addProtection(repo.trim(), rule.trim(), true) }, modifier = Modifier.fillMaxWidth()) {
                    Text("添加保护规则（要求 CI 状态检查）")
                }
            }
            items(protections) { Text(it, style = MaterialTheme.typography.bodySmall) }
            item {
                TextButton(onClick = { if (repo.isNotBlank()) viewModel.loadProtections(repo.trim()) }) { Text("查询保护规则") }
            }
            item { HorizontalDivider() }
            item { Text("成员管理（组织）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            item { OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("用户名") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = accessLevel, onValueChange = { accessLevel = it }, label = { Text("权限级别") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item {
                RowButtons(
                    add = { if (repo.isNotBlank() && username.isNotBlank()) viewModel.addMember(repo.trim(), username.trim(), accessLevel.trim()) },
                    remove = { if (repo.isNotBlank() && username.isNotBlank()) viewModel.removeMember(repo.trim(), username.trim()) },
                    addLabel = "添加成员", removeLabel = "移除成员",
                )
            }
            item { HorizontalDivider() }
            item { Text("制品与徽章", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            item { OutlinedTextField(value = pkgType, onValueChange = { pkgType = it }, label = { Text("制品类型（docker/helm/npm…）") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = pkgName, onValueChange = { pkgName = it }, label = { Text("制品名 / 制品库名") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item {
                RowButtons(
                    add = { if (repo.isNotBlank() && pkgName.isNotBlank()) viewModel.deletePackage(repo.trim(), pkgType.trim(), pkgName.trim()) },
                    remove = { if (pkgName.isNotBlank()) viewModel.deleteRegistry(pkgName.trim()) },
                    addLabel = "删除制品", removeLabel = "删除制品库",
                )
            }
            item { OutlinedTextField(value = badgeKey, onValueChange = { badgeKey = it }, label = { Text("徽章 key") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = badgeMessage, onValueChange = { badgeMessage = it }, label = { Text("徽章内容") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(value = sha, onValueChange = { sha = it }, label = { Text("Commit SHA（徽章 / Runner）") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item {
                Button(onClick = { if (repo.isNotBlank() && badgeKey.isNotBlank()) viewModel.uploadBadge(repo.trim(), badgeKey.trim(), badgeMessage, sha) }, modifier = Modifier.fillMaxWidth()) {
                    Text("上传徽章")
                }
            }
            item { HorizontalDivider() }
            item { Text("Runner 与任务集", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            item { OutlinedTextField(value = runnerId, onValueChange = { runnerId = it }, label = { Text("Runner ID") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item {
                RowButtons(
                    add = { if (repo.isNotBlank() && runnerId.isNotBlank()) viewModel.setRunnerActive(repo.trim(), runnerId.trim(), true) },
                    remove = { if (repo.isNotBlank() && runnerId.isNotBlank()) viewModel.setRunnerActive(repo.trim(), runnerId.trim(), false) },
                    addLabel = "启用 Runner", removeLabel = "停用 Runner",
                )
            }
            item { OutlinedTextField(value = mission, onValueChange = { mission = it }, label = { Text("任务集名称 / 路径") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
            item {
                RowButtons(
                    add = { if (repo.isNotBlank() && mission.isNotBlank()) viewModel.createMission(repo.trim(), mission.trim()) },
                    remove = { if (mission.isNotBlank()) viewModel.deleteMission(mission.trim()) },
                    addLabel = "创建任务集", removeLabel = "删除任务集",
                )
            }
            status?.let { item { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) } }
        }
    }
}

@Composable
private fun RowButtons(add: () -> Unit, remove: () -> Unit, addLabel: String, removeLabel: String) {
    androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(onClick = add, modifier = Modifier.weight(1f)) { Text(addLabel) }
        androidx.compose.material3.OutlinedButton(onClick = remove, modifier = Modifier.weight(1f)) { Text(removeLabel) }
    }
}
