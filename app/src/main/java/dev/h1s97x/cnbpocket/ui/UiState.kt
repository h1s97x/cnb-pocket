package dev.h1s97x.cnbpocket.ui

import dev.h1s97x.cnbpocket.core.net.CnbException

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Failed(val error: CnbException) : UiState<Nothing>
    data class Ready<T>(val value: T) : UiState<T>
}

fun <T> Result<T>.toUiState(): UiState<T> = fold(
    onSuccess = { UiState.Ready(it) },
    onFailure = { error ->
        UiState.Failed(error as? CnbException ?: CnbException.Network(error))
    },
)
