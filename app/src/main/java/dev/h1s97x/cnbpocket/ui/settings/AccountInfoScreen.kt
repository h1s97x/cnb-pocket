package dev.h1s97x.cnbpocket.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.h1s97x.cnbpocket.core.TokenScopes
import dev.h1s97x.cnbpocket.core.session.CnbSession
import dev.h1s97x.cnbpocket.data.repo.AccountInfoRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import dev.h1s97x.cnbpocket.ui.UiState
import dev.h1s97x.cnbpocket.ui.toUiState
import dev.h1s97x.cnbpocket.ui.components.AsyncContent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AccountInfo(
    val emails: List<String>,
    val verifiedEmails: Set<String>,
    val gpgKeys: List<String>,
    val scopes: List<String>,
)

class AccountInfoViewModel(
    private val session: CnbSession,
    private val repo: AccountInfoRepository,
) : ViewModel() {
    private val requests = RequestExecutor(viewModelScope)
    private val _state = MutableStateFlow<UiState<AccountInfo>>(UiState.Loading)
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.value = UiState.Loading
        requests.execute(
            block = {
                val emails = repo.emails(session)
                val gpg = repo.gpgKeys(session)
                val token = repo.tokenInfo(session)
                val verified = gpg.emails.orEmpty().filter { it.verified == true }
                    .mapNotNull { it.email }.toSet()
                AccountInfo(
                    emails = listOfNotNull(emails.email, emails.contactEmail).distinct() +
                        emails.emails.orEmpty(),
                    verifiedEmails = verified,
                    gpgKeys = gpg.emails.orEmpty().mapNotNull { it.email }.distinct(),
                    scopes = token.scopes.orEmpty(),
                )
            },
            onResult = { _state.value = it.toUiState() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AccountInfoScreen(
    session: CnbSession,
    accounts: AccountInfoRepository,
    onBack: () -> Unit,
    viewModel: AccountInfoViewModel = viewModel(factory = viewModelFactory {
        initializer { AccountInfoViewModel(session, accounts) }
    }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("账号与授权", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
        )
    }) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
            AsyncContent(state = state, modifier = Modifier.fillMaxWidth(), onRetry = viewModel::refresh) { info ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item { Text("邮箱", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(info.emails.distinct()) { email ->
                        Text(
                            if (email in info.verifiedEmails) "$email · 已认证" else email,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    item { HorizontalDivider() }
                    item { Text("GPG 公钥邮箱", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    if (info.gpgKeys.isEmpty()) item { Text("未配置 GPG 公钥", style = MaterialTheme.typography.bodyMedium) }
                    items(info.gpgKeys) { email ->
                        Text(
                            if (email in info.verifiedEmails) "$email · 已认证" else "$email · 未认证",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    item { HorizontalDivider() }
                    item { Text("令牌授权范围", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                    items(info.scopes) { scope ->
                        val label = TokenScopes.labels[scope.substringBefore(':')]
                        Text(
                            if (label == null) scope else "$label · $scope",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    item { TextButton(onClick = viewModel::refresh) { Text("刷新") } }
                }
            }
        }
    }
}
