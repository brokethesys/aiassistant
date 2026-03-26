package com.murat.avito.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.murat.avito.util.NetworkMonitor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel(
    private val firebaseAuth: FirebaseAuth,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthEvent>()
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    private var lastAction: (suspend () -> Unit)? = null

    fun updateEmail(value: String) {
        _uiState.update { it.copy(email = value) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value) }
    }

    fun signIn() {
        submit(isRegister = false)
    }

    fun register() {
        submit(isRegister = true)
    }

    fun retryLast() {
        val retryAction = lastAction ?: return
        viewModelScope.launch {
            retryAction.invoke()
        }
    }

    private fun submit(isRegister: Boolean) {
        viewModelScope.launch {
            val state = _uiState.value
            val email = state.email.trim()
            val password = state.password

            when {
                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    _events.emit(AuthEvent.ShowError("Введите корректный E-mail", false))
                    return@launch
                }

                password.length < 6 -> {
                    _events.emit(AuthEvent.ShowError("Пароль должен содержать минимум 6 символов", false))
                    return@launch
                }

                !networkMonitor.isOnline() -> {
                    lastAction = { submit(isRegister) }
                    _events.emit(AuthEvent.ShowError("Нет сети. Проверьте подключение и нажмите Повторить", true))
                    return@launch
                }
            }

            _uiState.update { it.copy(isLoading = true) }
            try {
                if (isRegister) {
                    firebaseAuth.createUserWithEmailAndPassword(email, password).await()
                } else {
                    firebaseAuth.signInWithEmailAndPassword(email, password).await()
                }
                _events.emit(AuthEvent.NavigateToChats)
            } catch (error: Exception) {
                val message = mapError(error)
                val canRetry = error is FirebaseNetworkException
                if (canRetry) {
                    lastAction = { submit(isRegister) }
                }
                _events.emit(AuthEvent.ShowError(message, canRetry))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun mapError(error: Exception): String {
        return when (error) {
            is FirebaseAuthInvalidCredentialsException -> "Неверный пароль или E-mail"
            is FirebaseAuthInvalidUserException -> "Пользователь не найден"
            is FirebaseNetworkException -> "Ошибка сети. Попробуйте снова"
            is FirebaseAuthException -> error.localizedMessage ?: "Ошибка Firebase (${error.errorCode})"
            else -> error.localizedMessage ?: "Не удалось выполнить авторизацию"
        }
    }
}
