package dev.h1s97x.cnbpocket.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val MIN_TOKEN_LENGTH = 20

data class LoginUiState(
    val apiBase: String = CnbHost.CNB_COOL.apiBase,
    val webBase: String = CnbHost.CNB_COOL.webBase,
    val oauthClientId: String = "",
    val token: String = "",
    val busy: Boolean = false,
    val error: CnbException? = null,
) {
    val canSubmitOAuth: Boolean get() = !busy && oauthClientId.isNotBlank()
    val canSubmit: Boolean get() = !busy && token.trim().length >= MIN_TOKEN_LENGTH
}

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(
        LoginUiState(oauthClientId = auth.oauthClientId().orEmpty()),
    )
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)

    fun onApiBaseChange(value: String) {
        val host = CnbHost.custom(value, _state.value.webBase)
        _state.update {
            it.copy(apiBase = value, oauthClientId = auth.oauthClientId(host).orEmpty(), error = null)
        }
    }

    fun onWebBaseChange(value: String) = _state.update { it.copy(webBase = value, error = null) }

    fun onOAuthClientIdChange(value: String) =
        _state.update { it.copy(oauthClientId = value, error = null) }

    fun onTokenChange(value: String) = _state.update { it.copy(token = value, error = null) }

    fun startOAuth(onAuthorizationUrl: (String) -> Unit) {
        if (_state.value.busy) return
        val host = currentHost()
        auth.authorizationUri(host, _state.value.oauthClientId)
            .onSuccess(onAuthorizationUrl)
            .onFailure { showError(it) }
    }

    fun completeOAuth(callback: String, onHandled: () -> Unit = {}) {
        if (_state.value.busy) {
            onHandled()
            return
        }
        _state.update { it.copy(busy = true, error = null) }
        requests.execute(
            block = { auth.completeOAuth(callback).getOrThrow() },
            onResult = { result ->
                result.onSuccess { _state.update { it.copy(busy = false) } }
                    .onFailure { error -> _state.update { it.copy(busy = false) }; showError(error) }
                onHandled()
            },
        )
    }

    fun submit() {
        val current = _state.value
        if (current.busy) return
        val host = currentHost()
        val token = current.token.trim()
        val problem = when {
            !host.apiBase.startsWith("https://") -> "接口地址要以 https:// 开头，例如 https://api.cnb.cool/"
            token.length < MIN_TOKEN_LENGTH -> "把 CNB 的访问令牌整段粘进来（至少 $MIN_TOKEN_LENGTH 位）"
            else -> null
        }
        if (problem != null) {
            _state.update { it.copy(error = CnbException.InvalidInput(problem)) }
            return
        }

        _state.update { it.copy(busy = true, error = null) }
        requests.execute(
            block = { auth.signIn(host, token).getOrThrow() },
            onResult = { result ->
                result.onSuccess { _state.update { it.copy(busy = false) } }
                    .onFailure { error -> _state.update { it.copy(busy = false) }; showError(error) }
            },
        )
    }

    private fun showError(error: Throwable) {
        _state.update {
            it.copy(
                error = error as? CnbException
                    ?: CnbException.InvalidInput(error.message ?: "登录失败"),
            )
        }
    }

    private fun currentHost(): CnbHost {
        val current = _state.value
        val apiBase = current.apiBase.trim()
        val webBase = current.webBase.trim().ifEmpty { inferWebBase(apiBase) }
        return CnbHost.custom(apiBase, webBase)
    }
}

private fun inferWebBase(apiBase: String): String =
    "https://" + apiBase.substringAfter("://").substringBefore('/').removePrefix("api.")
