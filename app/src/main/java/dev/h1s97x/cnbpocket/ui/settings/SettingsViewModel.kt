package dev.h1s97x.cnbpocket.ui.settings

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

data class SettingsUiState(
    val host: CnbHost,
    val account: CnbUser? = null,
    val scopes: List<String> = emptyList(),
    val tokenTail: String? = null,
    val busy: Boolean = false,
    val error: CnbException? = null,
)

/**
 * 设置页承担一件在 CNB 上特别重要的事：把令牌的授权范围摊开给用户看。
 * 缺 scope 时接口是 403 而不是 401，不看这里根本猜不到原因。
 */
class SettingsViewModel(private val auth: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState(host = auth.host))
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            auth.currentUser()
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            busy = false,
                            error = e as? CnbException
                                ?: CnbException.InvalidInput(e.message ?: "读取失败"),
                        )
                    }
                }
                .onSuccess { user ->
                    val info = auth.tokenInfo()
                    _state.update {
                        it.copy(
                            busy = false,
                            account = user,
                            scopes = info?.scopes.orEmpty(),
                            tokenTail = auth.tokenTail(),
                        )
                    }
                }
        }
    }

    fun signOut() {
        auth.signOut()
    }
}
