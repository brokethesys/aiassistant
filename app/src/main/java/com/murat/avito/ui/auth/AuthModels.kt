package com.murat.avito.ui.auth

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false
)

sealed interface AuthEvent {
    data object NavigateToChats : AuthEvent
    data class ShowError(val message: String, val canRetry: Boolean) : AuthEvent
}
