package dev.h1s97x.cnbpocket.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.h1s97x.cnbpocket.BuildConfig
import dev.h1s97x.cnbpocket.ui.components.DetailCard
import dev.h1s97x.cnbpocket.ui.components.SectionHeading
import dev.h1s97x.cnbpocket.ui.components.TopBarTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ThirdParty(val name: String, val license: String, val licenseAsset: String)

private val THIRD_PARTY = listOf(
    ThirdParty("AndroidX（core / activity / lifecycle / navigation / security-crypto）", "Apache-2.0", "Apache-2.0.txt"),
    ThirdParty("Jetpack Compose（ui / material3 / material-icons）", "Apache-2.0", "Apache-2.0.txt"),
    ThirdParty("Kotlin 标准库、kotlinx-coroutines、kotlinx-serialization", "Apache-2.0", "Apache-2.0.txt"),
    ThirdParty("Retrofit 与 kotlinx-serialization 转换器", "Apache-2.0", "Apache-2.0.txt"),
    ThirdParty("OkHttp、Okio", "Apache-2.0", "Apache-2.0.txt"),
    ThirdParty("Error Prone annotations", "Apache-2.0", "Apache-2.0.txt"),
    ThirdParty("Nunito 字体", "SIL OFL 1.1", "OFL-Nunito.txt"),
    ThirdParty("Geist Mono 字体", "SIL OFL 1.1", "OFL-Geist.txt"),
)

private val PRIVACY_POINTS = listOf(
    "只用你的令牌访问你配置的 CNB 实例，不向任何第三方服务器发请求。",
    "令牌加密保存在本机；已读状态、草稿、下载记录等非敏感数据以明文保存在应用私有存储。",
    "只申请网络权限；不集成统计、崩溃上报、广告或推送 SDK。",
    "关闭云备份与设备迁移，卸载应用即删除全部本机数据。",
    "授权在系统浏览器中完成，应用不接触账号密码，安装包内不含 Client Secret。",
    "调试构建会打印脱敏的 HTTP 基本日志，发布构建不打印请求日志。",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var license by remember { mutableStateOf<Pair<String, String>?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { TopBarTitle("关于与许可") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionHeading("版本")
            DetailCard {
                Text(
                    "CNB Pocket ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "CNB（cnb.cool）的第三方客户端，与 CNB 官方无关。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionHeading("隐私说明")
            DetailCard {
                PRIVACY_POINTS.forEach {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }

            SectionHeading("第三方组件")
            DetailCard {
                THIRD_PARTY.forEach { item ->
                    Text(
                        item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        item.license,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = {
                            scope.launch {
                                license = item.name to withContext(Dispatchers.IO) {
                                    readLicense(context, item.licenseAsset)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("查看许可全文")
                    }
                }
            }
        }
    }

    license?.let { (name, text) ->
        AlertDialog(
            onDismissRequest = { license = null },
            confirmButton = { TextButton(onClick = { license = null }) { Text("关闭") } },
            title = { Text(name) },
            text = {
                SelectionContainer {
                    Text(
                        text,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                    )
                }
            },
        )
    }
}

private fun readLicense(context: Context, name: String): String =
    context.assets.open("licenses/$name").bufferedReader().use { it.readText() }
