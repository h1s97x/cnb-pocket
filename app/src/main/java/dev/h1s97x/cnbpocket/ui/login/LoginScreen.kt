package dev.h1s97x.cnbpocket.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
    oauthCallback: String? = null,
    onOAuthCallbackHandled: () -> Unit = {},
    viewModel: LoginViewModel = viewModel(factory = viewModelFactory {
        initializer { LoginViewModel(auth) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current
    var advanced by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(oauthCallback) {
        if (oauthCallback != null) {
            viewModel.completeOAuth(oauthCallback, onOAuthCallbackHandled)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "CNB Pocket",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("CNB", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "连接你的 CNB",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "浏览器授权 · 令牌只保存在这台设备",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                "推荐使用 CNB 授权登录：跳转浏览器确认权限后自动返回，访问令牌到期后会自动续期，无需再手动粘贴长令牌。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = state.oauthClientId,
                onValueChange = viewModel::onOAuthClientIdChange,
                label = { Text("OAuth Client ID") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            )
            Text(
                "Client ID 来自 CNB 已审核登记的 OAuth 应用；回调地址填 cnbpocket://oauth/callback。应用内不保存 Client Secret。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            state.error?.let { ErrorText(it) }

            Button(
                onClick = { viewModel.startOAuth(browser::openUri) },
                enabled = state.canSubmitOAuth,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                if (state.busy) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp).semantics { contentDescription = "正在连接" },
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (state.busy) "正在连接…" else "在浏览器中授权 CNB",
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            TextButton(
                onClick = { advanced = !advanced },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (advanced) "收起高级选项" else "高级：实例地址 / 手动访问令牌")
            }

            if (advanced) {
                HorizontalDivider()
                OutlinedTextField(
                    value = state.apiBase,
                    onValueChange = viewModel::onApiBaseChange,
                    label = { Text("接口地址（API）") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    value = state.webBase,
                    onValueChange = viewModel::onWebBaseChange,
                    label = { Text("站点地址（网页）") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                )
                TextButton(
                    onClick = {
                        viewModel.onApiBaseChange("https://api.cnb.cool/")
                        viewModel.onWebBaseChange("https://cnb.cool")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("恢复默认公有云地址")
                }

                HorizontalDivider()
                Text(
                    "手动访问令牌（备用）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "OAuth 应用尚未登记时，可在个人设置 → 访问令牌中创建令牌。基础功能只需 account-profile、account-engage、repo-basic-info 的读权限；其他功能按需授予 r，不需要 repo-code。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                    enabled = state.canSubmit,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    Text(if (state.busy) "校验中…" else "使用访问令牌登录", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
