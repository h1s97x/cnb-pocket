package dev.h1s97x.cnbpocket.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.ui.components.ErrorText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    auth: AuthRepository,
    onBack: () -> Unit,
    oauthCallback: String? = null,
    onOAuthCallbackHandled: () -> Unit = {},
    viewModel: LoginViewModel = viewModel(factory = viewModelFactory {
        initializer { LoginViewModel(auth) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current
    val oauthAvailable = state.oauthClientId.isNotBlank()
    var advanced by rememberSaveable(oauthAvailable) { mutableStateOf(!oauthAvailable) }
    var instance by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(oauthCallback) {
        if (oauthCallback != null) {
            viewModel.completeOAuth(oauthCallback)
            onOAuthCallbackHandled()
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onReturnedToApp()
        onPauseOrDispose {}
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("登录 CNB") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("让你的项目随身可用", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "登录后查看个人仓库、关注动态和工作项。现在不登录也可以返回继续浏览公开项目。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.error?.let { ErrorText(it) }

            if (oauthAvailable) {
                when {
                    state.completingOAuth -> {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp).semantics { contentDescription = "正在完成登录" },
                            )
                            Text("正在完成登录…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    state.awaitingAuthorization -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("等待浏览器授权…", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "请在浏览器中确认授权，完成后会自动返回应用。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (state.authorizationReturned) {
                                    Text(
                                        "未收到授权结果。如果已在浏览器取消或关闭页面，可重新授权或取消。",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Button(
                                        onClick = { viewModel.startOAuth { browser.openUri(it) } },
                                        enabled = state.canSubmitOAuth,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) { Text("重新打开浏览器") }
                                    TextButton(
                                        onClick = viewModel::cancelAuthorization,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text("取消等待") }
                                }
                            }
                        }
                    }
                    else -> {
                        Button(
                            onClick = { viewModel.startOAuth { browser.openUri(it) } },
                            enabled = state.canSubmitOAuth,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        ) { Text("使用 CNB 授权登录") }
                        Text(
                            "会打开系统浏览器，在 CNB 确认授权后自动返回应用，无需填写应用参数。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    "基础浏览需要账号资料、账号互动与仓库基本信息的读权限；其他功能按需授权，无需授予写权限。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "CNB 目前暂不开放第三方 OAuth 应用登记，浏览器授权暂不可用。请使用下方访问令牌登录，或先不登录继续浏览公开项目。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("暂不登录，继续浏览") }
            HorizontalDivider()
            if (oauthAvailable) {
                TextButton(onClick = { advanced = !advanced }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (advanced) "收起高级方式" else "高级方式（访问令牌 / 企业实例）")
                }
            }
            if (advanced || !oauthAvailable) {
                Text("使用访问令牌登录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "在 CNB 的个人设置 → 访问令牌中创建并复制令牌，然后粘贴到下方。令牌仅加密保存在这台设备。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "创建令牌时请至少勾选核心权限：account-profile:r、account-engage:r、repo-basic-info:r。" +
                        "缺少 repo-basic-info:r 会导致仓库列表与探索打不开；按需再勾 repo-code:r、repo-issue:r、" +
                        "repo-pr:r、repo-notes:r、repo-cnb-history:r、repo-cnb-trigger:r、repo-release:r 等。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = { browser.openUri(state.webBase.trimEnd('/') + "/profile/token") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("打开 CNB 访问令牌设置")
                }
                OutlinedTextField(
                    value = state.token,
                    onValueChange = viewModel::onTokenChange,
                    label = { Text("访问令牌") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                )
                Button(
                    onClick = viewModel::submit,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    if (state.busy && !state.completingOAuth) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp).semantics { contentDescription = "正在登录" },
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(if (state.busy && !state.completingOAuth) "正在登录…" else "登录", fontWeight = FontWeight.Bold)
                }
                Text(
                    "基础浏览需要账号资料、账号互动与仓库基本信息的读权限；其他功能按需授权，无需授予写权限。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider()
                TextButton(onClick = { instance = !instance }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (instance) "收起实例设置" else "企业 / 私有实例设置")
                }
                if (instance) {
                    OutlinedTextField(
                        value = state.apiBase,
                        onValueChange = viewModel::onApiBaseChange,
                        label = { Text("接口地址（API）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                    )
                    OutlinedTextField(
                        value = state.webBase,
                        onValueChange = viewModel::onWebBaseChange,
                        label = { Text("站点地址（网页）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    )
                    TextButton(onClick = {
                        viewModel.onApiBaseChange("https://api.cnb.cool/")
                        viewModel.onWebBaseChange("https://cnb.cool")
                    }) { Text("恢复默认公有云地址") }
                }
            }
        }
    }
}
