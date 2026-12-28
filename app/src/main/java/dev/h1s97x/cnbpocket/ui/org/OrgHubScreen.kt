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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import dev.h1s97x.cnbpocket.data.repo.GeneratedInsightRepository
import dev.h1s97x.cnbpocket.data.repo.GeneratedOrgRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class OrgHubData(
    val groups: List<String> = emptyList(),
    val members: List<String> = emptyList(),
    val registries: List<String> = emptyList(),
    val packages: List<String> = emptyList(),
    val missions: List<String> = emptyList(),
)

class OrgHubViewModel(
    private val session: CnbSession,
    private val orgs: GeneratedOrgRepository,
    private val insights: GeneratedInsightRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _state = MutableStateFlow<UiState<OrgHubData>>(UiState.Loading)
    val state = _state.asStateFlow()

    fun load(slug: String, tab: Int) {
        _state.value = UiState.Loading
        requests.execute(
            block = {
                val key = slug.trim()
                when (tab) {
                    0 -> OrgHubData(groups = orgs.topGroups(session).mapNotNull { it.path ?: it.name })
                    1 -> OrgHubData(members = orgs.members(session, key).mapNotNull { it.username })
                    2 -> {
                        val registries = orgs.registries(session, key).mapNotNull { it.path ?: it.name }
                        val packages = if (key.contains('/')) orgs.packages(session, key).mapNotNull { it.name } else emptyList()
                        OrgHubData(registries = registries, packages = packages)
                    }
                    3 -> OrgHubData(missions = orgs.missions(session, key).mapNotNull { it.path ?: it.name })
                    else -> OrgHubData(
                        groups = insights.quota(session, key) +
                            (if (key.contains('/')) insights.security(session, key) else emptyList()) +
                            insights.runners(session, key) +
                            insights.searchPublic(session, key).take(10) +
                            insights.calendar(session, key).takeLast(10),
                    )
                }
            },
            onResult = { _state.value = it.toUiState() },
        )
    }
}

private val TABS = listOf("组织", "成员", "制品库", "任务集", "平台信息")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OrgHubScreen(
    session: CnbSession,
    orgs: GeneratedOrgRepository,
    insights: GeneratedInsightRepository,
    initialSlug: String,
    onOpenAdmin: () -> Unit,
    onBack: () -> Unit,
    viewModel: OrgHubViewModel = viewModel(factory = viewModelFactory {
        initializer { OrgHubViewModel(session, orgs, insights) }
    }),
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var slug by rememberSaveable { mutableStateOf(initialSlug) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.load(slug, tab) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("组织与平台", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            } },
            actions = { androidx.compose.material3.TextButton(onClick = onOpenAdmin) { Text("管理") } },
        )
    }) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                TABS.forEachIndexed { index, label ->
                    Tab(selected = tab == index, onClick = { tab = index; viewModel.load(slug, index) }, text = { Text(label) })
                }
            }
            if (tab != 0) {
                OutlinedTextField(
                    value = slug,
                    onValueChange = { slug = it },
                    label = { Text("组织 / 仓库路径") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
                TextButton(onClick = { viewModel.load(slug, tab) }, modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text("查询")
                }
            }
            AsyncContent(state = state, modifier = Modifier.fillMaxWidth(), onRetry = { viewModel.load(slug, tab) }) { data ->
                val lines = when (tab) {
                    0 -> data.groups
                    1 -> data.members
                    2 -> data.registries + data.packages
                    3 -> data.missions
                    else -> data.groups
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (lines.isEmpty()) item { Text("暂无数据") }
                    items(lines) { Text(it, style = MaterialTheme.typography.bodyLarge) }
                }
            }
        }
    }
}
