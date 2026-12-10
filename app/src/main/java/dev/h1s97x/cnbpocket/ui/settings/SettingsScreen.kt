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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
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
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAbout: () -> Unit,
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
                        "设置",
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
                    state.account?.displayName ?: "未登录",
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

            SettingsGroup(title = "实例与令牌") {
                SettingsValue(label = "接口地址", value = state.host.apiBase)
                SettingsValue(label = "站点地址", value = state.host.webBase)
                SettingsValue(
                    label = "授权方式",
                    value = if (state.usesOAuth) "OAuth · 自动续期" else "访问令牌 · 手动",
                )
                state.oauthClientId?.let { SettingsValue(label = "OAuth Client ID", value = it) }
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
