package dev.h1s97x.cnbpocket.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.h1s97x.cnbpocket.core.CnbHost
import dev.h1s97x.cnbpocket.core.net.CnbException
import dev.h1s97x.cnbpocket.core.model.CnbUser
import dev.h1s97x.cnbpocket.data.repo.AuthRepository
import dev.h1s97x.cnbpocket.ui.RequestExecutor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsUiState(
    val host: CnbHost,
    val account: CnbUser? = null,
    val scopes: List<String> = emptyList(),
    val tokenTail: String? = null,
    val oauthClientId: String? = null,
    val usesOAuth: Boolean = false,
    val signingOut: Boolean = false,
    val busy: Boolean = false,
    val error: CnbException? = null,
)

/** 展示令牌授权范围；CNB 缺少 scope 时返回 403 而非 401。 */
class SettingsViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState(host = auth.host))
    val state = _state.asStateFlow()
    private val requests = RequestExecutor(viewModelScope)

    init {
        refresh()
    }

    fun refresh() {
        _state.update { it.copy(busy = true, error = null) }
        requests.execute(
            block = {
                val user = auth.currentUser().getOrThrow()
                user to auth.tokenInfo()
            },
            onResult = { result ->
                result.onSuccess { (user, info) ->
                    _state.update {
                        it.copy(
                            busy = false,
                            account = user,
                            scopes = info?.scopes.orEmpty(),
                            tokenTail = auth.tokenTail(),
                            oauthClientId = auth.oauthClientId(),
                            usesOAuth = auth.usesOAuth(),
                        )
                    }
                }.onFailure { error ->
                    _state.update {
                        it.copy(
                            busy = false,
                            error = error as? CnbException
                                ?: CnbException.InvalidInput(error.message ?: "读取失败"),
                        )
                    }
                }
            },
        )
    }

    fun signOut() {
        if (_state.value.signingOut) return
        _state.update { it.copy(signingOut = true) }
        requests.execute(
            block = { auth.signOut() },
            onResult = {},
        )
    }
}
