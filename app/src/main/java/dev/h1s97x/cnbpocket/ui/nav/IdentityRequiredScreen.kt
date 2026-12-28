package dev.h1s97x.cnbpocket.ui.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.components.ErrorText
import dev.h1s97x.cnbpocket.ui.components.TopBarTitle
import dev.h1s97x.cnbpocket.ui.toUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SignInPromptScreen(
    title: String,
    message: String,
    onSignIn: () -> Unit,
    onExplore: () -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { TopBarTitle(title) }) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("登录后，与你的项目保持连接", style = MaterialTheme.typography.headlineSmall)
            Text(message, style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) { Text("登录 CNB") }
            TextButton(onClick = onExplore, modifier = Modifier.fillMaxWidth()) { Text("先探索公开项目") }
        }
    }
}

internal class IdentityRequiredViewModel(private val auth: AuthRepository) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _state = MutableStateFlow<UiState<CnbUser>>(UiState.Loading)
    val state = _state.asStateFlow()

    init { retry() }

    fun retry() {
        _state.value = UiState.Loading
        requests.execute(
            block = { auth.currentUser().getOrThrow() },
            onResult = { _state.value = it.toUiState() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun IdentityRequiredScreen(
    title: String,
    auth: AuthRepository,
    onBack: (() -> Unit)? = null,
    model: IdentityRequiredViewModel = viewModel(factory = viewModelFactory {
        initializer { IdentityRequiredViewModel(auth) }
    }),
) {
    val state by model.state.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(
            title = { TopBarTitle(title) },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            },
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("确认当前账号后才能加载此页面，不会读取其他账号的数据。")
            when (val current = state) {
                is UiState.Failed -> {
                    ErrorText(current.error)
                    TextButton(onClick = model::retry) { Text("重试账号信息") }
                }
                else -> Text("正在确认账号…")
            }
        }
    }
}
