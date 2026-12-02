package dev.h1s97x.cnbpocket.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.data.model.CnbUser
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val MIN_TOKEN_LENGTH = 20

data class LoginUiState(
    val apiBase: String = CnbHost.CNB_COOL.apiBase,
    val webBase: String = CnbHost.CNB_COOL.webBase,
    val token: String = "",
    val busy: Boolean = false,
    val error: CnbException? = null,
    val signedInAs: CnbUser? = null,
) {
    val canSubmit: Boolean get() = !busy && token.trim().length >= MIN_TOKEN_LENGTH
}

class LoginViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state = _state.asStateFlow()

    fun onApiBaseChange(value: String) = _state.update { it.copy(apiBase = value, error = null) }

    fun onWebBaseChange(value: String) = _state.update { it.copy(webBase = value, error = null) }

    fun onTokenChange(value: String) = _state.update { it.copy(token = value, error = null) }

    fun submit() {
        val current = _state.value
        val apiBase = current.apiBase.trim()
        val webBase = current.webBase.trim().ifEmpty { inferWebBase(apiBase) }
        val token = current.token.trim()
        val problem = when {
            !apiBase.startsWith("https://") -> "接口地址要以 https:// 开头，例如 https://api.cnb.cool/"
            token.length < MIN_TOKEN_LENGTH -> "把 CNB 的访问令牌整段粘进来（至少 $MIN_TOKEN_LENGTH 位）"
            else -> null
        }
        if (problem != null) {
            _state.update { it.copy(error = CnbException.InvalidInput(problem)) }
            return
        }
        if (current.busy) return

        val host = CnbHost.custom(apiBase, webBase)
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            auth.signIn(host, token)
                .onSuccess { _state.update { s -> s.copy(busy = false, signedInAs = it) } }
                .onFailure { e ->
                    _state.update { s ->
                        s.copy(
                            busy = false,
                            error = e as? CnbException
                                ?: CnbException.InvalidInput(e.message ?: "登录失败"),
                        )
                    }
                }
        }
    }
}

/** 只填了接口地址时，按 CNB 的命名习惯推出站点地址（api.cnb.cool → cnb.cool）。 */
private fun inferWebBase(apiBase: String): String =
    "https://" + apiBase.substringAfter("://").substringBefore('/').removePrefix("api.")
