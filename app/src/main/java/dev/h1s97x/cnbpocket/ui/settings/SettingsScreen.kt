package dev.h1s97x.cnbpocket.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.TokenScopes
import dev.h1s97x.cnbpocket.core.grants
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.ui.components.ErrorText
import dev.h1s97x.cnbpocket.ui.theme.CnbMono

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    auth: AuthRepository,
    onOpenLogin: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenMyIssues: () -> Unit,
    onOpenAccountInfo: () -> Unit,
    onOpenWorkspaces: () -> Unit,
    onOpenOrgHub: (String) -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = viewModelFactory {
        initializer { SettingsViewModel(auth) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current
    val missingCore = TokenScopes.core.filterNot { state.scopes.grants(it) }
    val missingFeatures = TokenScopes.features
        .filterValues { scopes -> scopes.any { required -> !state.scopes.grants(required) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "我的",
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
        Column(
            Modifier
                .fillMaxWidth()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            state.error?.let {
                ErrorText(it)
            }

            SettingsGroup(title = "账号") {
                Text(
                    state.account?.displayName ?: auth.username() ?: "正在确认账号…",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                state.account?.username?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    "仓库 ${state.account?.repoCount ?: "-"}  ·  Star ${state.account?.starsCount ?: "-"}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            SettingsGroup(title = "工作项") {
                TextButton(onClick = onOpenMyIssues, modifier = Modifier.fillMaxWidth()) {
                    Text("我的 Issue", fontWeight = FontWeight.Bold)
                }
            }

            SettingsGroup(title = "实例与令牌") {
                SettingsValue(label = "接口地址", value = state.host.apiBase)
                SettingsValue(label = "站点地址", value = state.host.webBase)
                SettingsValue(
                    label = "授权方式",
                    value = if (state.usesOAuth) "OAuth · 自动续期" else "访问令牌 · 手动",
                )
                SettingsValue(
                    label = "访问令牌",
                    value = "····${state.tokenTail ?: "未保存"}",
                )
                Text(
                    "令牌加密保存在本机，不随云备份导出。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = { browser.openUri(state.host.webBase) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("在浏览器中打开 CNB", fontWeight = FontWeight.Bold)
                }
            }

            SettingsGroup(title = "授权范围 · ${state.scopes.size}") {
                if (state.scopes.isEmpty()) {
                    Text(
                        "读不到授权范围，说明这个令牌可能不支持 introspect 接口，或缺少相关权限。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.scopes.forEach {
                        val label = TokenScopes.labels[it.substringBefore(':')]
                        Text(
                            if (label == null) it else "$label · $it",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = CnbMono,
                        )
                    }
                }

                if (state.scopes.isNotEmpty() && missingCore.isNotEmpty()) {
                    HorizontalDivider(
                        thickness = 2.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Text(
                        "核心功能缺少：${missingCore.joinToString()}。只授予 r 即可，rw 同样满足读权限。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (state.scopes.isNotEmpty() && missingFeatures.isNotEmpty()) {
                    Text(
                        "以下功能未授权，不影响其他页面：" +
                            missingFeatures.entries.joinToString("；") { (feature, scopes) ->
                                "$feature 需要 ${scopes.joinToString()}"
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SettingsGroup(title = "云端能力") {
                TextButton(onClick = onOpenWorkspaces, modifier = Modifier.fillMaxWidth()) {
                    Text("云原生开发环境", fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onOpenAccountInfo, modifier = Modifier.fillMaxWidth()) {
                    Text("账号与授权（邮箱 / GPG / 权限范围）", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { onOpenOrgHub(state.account?.username.orEmpty()) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("组织、成员、制品库与任务集", fontWeight = FontWeight.Bold)
                }
            }

            SettingsGroup(title = "下载") {
                Text(
                    "Release 附件下载在应用内进行，离开页面不会中断；记录按实例和账号隔离。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onOpenDownloads,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("下载记录与清理", fontWeight = FontWeight.Bold)
                }
            }

            SettingsGroup(title = "阅读与隐私") {
                Text(
                    "README 图片不会自动加载，只显示替代文本与目标域名或仓库内路径占位；普通链接需要点击后才会交给系统浏览器打开。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "应用不使用内嵌 WebView：CNB 业务链接直接进原生页面，文档站与其他 HTTPS 页面交给系统浏览器，不向网页注入应用令牌，也不保留网页 Cookie 或登录态。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "最近浏览与阅读位置按实例和账号保存在本机，退出登录时清除；HTTP 缓存位于应用私有 cacheDir，每个实例最多 10 MiB，切换账号或退出登录时清空。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsGroup(title = "关于") {
                TextButton(
                    onClick = onOpenAbout,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("关于与许可（隐私说明、第三方组件）", fontWeight = FontWeight.Bold)
                }
            }

            SettingsGroup(title = "账号操作") {
                TextButton(
                    onClick = onOpenLogin,
                    enabled = !state.signingOut,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("切换账号 / 重新授权", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = viewModel::signOut,
                    enabled = !state.signingOut,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (state.signingOut) "正在退出…" else "退出登录",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    if (state.usesOAuth) {
                        "退出时会尝试撤销 CNB 上的访问令牌和刷新令牌，并清除本机凭据。"
                    } else {
                        "退出只清除本机令牌；如需吊销手动令牌，请到 CNB 的访问令牌设置中删除。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GuestSettingsScreen(
    onSignIn: () -> Unit,
    onExplore: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(title = { Text("我的", fontWeight = FontWeight.ExtraBold) })
    }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SettingsGroup("尚未登录") {
                Text("先探索，也可以随时登录", style = MaterialTheme.typography.titleLarge)
                Text(
                    "登录后查看你的仓库、关注动态与工作项；不登录也能浏览公开项目。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) { Text("登录 CNB") }
                TextButton(onClick = onExplore, modifier = Modifier.fillMaxWidth()) { Text("继续探索公开项目") }
            }
            SettingsGroup("关于") {
                TextButton(onClick = onOpenAbout, modifier = Modifier.fillMaxWidth()) {
                    Text("关于与许可（隐私说明、第三方组件）", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun SettingsValue(
    label: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = CnbMono,
        )
    }
}
