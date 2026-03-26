package com.murat.avito.ui.profile

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.storage.FirebaseStorage
import com.murat.avito.data.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class ProfileUiState(
    val name: String = "",
    val editableName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String? = null,
    val darkThemeEnabled: Boolean = false,
    val consumedTokens: Int = 0,
    val isLoading: Boolean = false,
    val isEditingName: Boolean = false
)

sealed interface ProfileEvent {
    data object LoggedOut : ProfileEvent
    data class ShowError(val message: String) : ProfileEvent
    data class ShowInfo(val message: String) : ProfileEvent
}

class ProfileViewModel(
    private val firebaseAuth: FirebaseAuth,
    private val firebaseStorage: FirebaseStorage,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ProfileEvent>()
    val events: SharedFlow<ProfileEvent> = _events.asSharedFlow()

    init {
        reloadUser()
        viewModelScope.launch {
            settingsRepository.darkThemeEnabled.collect { enabled ->
                _uiState.update { it.copy(darkThemeEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            settingsRepository.consumedTokens.collect { tokens ->
                _uiState.update { it.copy(consumedTokens = tokens) }
            }
        }
    }

    fun toggleTheme(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDarkTheme(enabled)
        }
    }

    fun startEditingName() {
        _uiState.update { it.copy(isEditingName = true, editableName = it.name) }
    }

    fun cancelEditingName() {
        _uiState.update { it.copy(isEditingName = false, editableName = it.name) }
    }

    fun updateEditableName(value: String) {
        _uiState.update { it.copy(editableName = value) }
    }

    fun saveName() {
        viewModelScope.launch {
            val user = firebaseAuth.currentUser ?: return@launch
            val name = _uiState.value.editableName.trim()
            if (name.isBlank()) {
                _events.emit(ProfileEvent.ShowError("Имя не может быть пустым"))
                return@launch
            }
            _uiState.update { it.copy(isLoading = true) }
            try {
                user.updateProfile(userProfileChangeRequest {
                    displayName = name
                }).await()
                reloadUser()
                _uiState.update { it.copy(isEditingName = false) }
                _events.emit(ProfileEvent.ShowInfo("Имя обновлено"))
            } catch (error: Exception) {
                _events.emit(ProfileEvent.ShowError(error.localizedMessage ?: "Не удалось сохранить имя"))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onPhotoSelected(uri: Uri) {
        viewModelScope.launch {
            val user = firebaseAuth.currentUser ?: return@launch
            _uiState.update { it.copy(isLoading = true) }
            try {
                val ref = firebaseStorage.reference
                    .child("profile_photos")
                    .child("${user.uid}.jpg")

                ref.putFile(uri).await()
                val downloadUri = ref.downloadUrl.await()

                user.updateProfile(userProfileChangeRequest {
                    photoUri = downloadUri
                }).await()
                reloadUser()
                _events.emit(ProfileEvent.ShowInfo("Фото обновлено"))
            } catch (error: Exception) {
                _events.emit(ProfileEvent.ShowError(error.localizedMessage ?: "Не удалось обновить фото"))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun logout() {
        firebaseAuth.signOut()
        viewModelScope.launch {
            _events.emit(ProfileEvent.LoggedOut)
        }
    }

    private fun reloadUser() {
        val user = firebaseAuth.currentUser
        _uiState.update {
            it.copy(
                name = user?.displayName.orEmpty().ifBlank { "Пользователь" },
                editableName = user?.displayName.orEmpty().ifBlank { "Пользователь" },
                email = user?.email.orEmpty().ifBlank { "Не указан" },
                phone = user?.phoneNumber.orEmpty().ifBlank { "Не указан" },
                photoUrl = user?.photoUrl?.toString()
            )
        }
    }
}
