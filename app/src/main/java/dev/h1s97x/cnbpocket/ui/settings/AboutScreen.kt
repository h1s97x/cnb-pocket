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
    "应用自身的请求只发往你配置的 CNB 实例与 CNB 官方公开网页（cnb.cool / docs.cnb.cool），不集成统计、崩溃上报、广告或推送 SDK。",
    "访问令牌、刷新令牌、待完成的 OAuth 状态与 Issue 草稿加密保存在 EncryptedSharedPreferences；实例地址、已读状态、关注仓库、PR 已阅、下载记录、最近浏览与阅读位置以明文保存在应用私有存储。",
    "应用不使用内嵌 WebView：CNB 仓库、代码、Issue/PR、Release 与构建链接在应用内以原生页面打开，文档站与其他 HTTPS 页面交给系统浏览器；应用不向网页注入令牌，也不保留网页 Cookie 或登录态。",
    "README 图片不会自动加载，只显示替代文本与目标域名或仓库内路径占位；外部链接只有在点击后才会交给系统浏览器打开。",
    "HTTP 响应缓存位于应用私有 cacheDir，每个实例最多 10 MiB，退出登录或切换账号时清空。",
    "只申请网络权限；不申请存储、位置、通讯录等权限。关闭云备份与设备迁移，卸载应用即删除全部本机数据。",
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
