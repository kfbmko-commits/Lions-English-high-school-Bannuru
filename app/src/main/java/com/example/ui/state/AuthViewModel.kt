package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserEntity
import com.example.data.repository.AuthRepository
import com.example.data.security.ThemeMode
import com.example.data.seed.SslcCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthTab { SIGN_IN, REGISTER }

data class AuthUiState(
    val initialized: Boolean = false,
    val activeTab: AuthTab = AuthTab.SIGN_IN,
    val hasExistingAccounts: Boolean = false,
    val identifier: String = "",
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val boardName: String = SslcCatalog.BOARD_OPTIONS.first(),
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val activeUser: StateFlow<UserEntity?> = authRepository.activeUser
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val themeMode: StateFlow<ThemeMode> = authRepository.themeMode

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val hasAccounts = authRepository.hasExistingAccounts()
            _uiState.update {
                it.copy(
                    initialized = true,
                    hasExistingAccounts = hasAccounts,
                    activeTab = if (hasAccounts) AuthTab.SIGN_IN else AuthTab.REGISTER
                )
            }
        }
    }

    fun selectTab(tab: AuthTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                errorMessage = null,
                statusMessage = null,
                password = "",
                confirmPassword = ""
            )
        }
    }

    fun onIdentifierChanged(value: String) = _uiState.update { it.copy(identifier = value, errorMessage = null) }
    fun onFullNameChanged(value: String) = _uiState.update { it.copy(fullName = value, errorMessage = null) }
    fun onUsernameChanged(value: String) = _uiState.update { it.copy(username = value, errorMessage = null) }
    fun onEmailChanged(value: String) = _uiState.update { it.copy(email = value, errorMessage = null) }
    fun onBoardChanged(value: String) = _uiState.update { it.copy(boardName = value) }
    fun onPasswordChanged(value: String) = _uiState.update { it.copy(password = value, errorMessage = null) }
    fun onConfirmPasswordChanged(value: String) = _uiState.update { it.copy(confirmPassword = value, errorMessage = null) }
    fun togglePasswordVisibility() = _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    fun toggleConfirmPasswordVisibility() = _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, statusMessage = null) }

    fun submitSignIn() {
        val current = _uiState.value
        if (current.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.login(current.identifier, current.password)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            password = "",
                            confirmPassword = "",
                            errorMessage = null,
                            hasExistingAccounts = true
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to sign in."
                        )
                    }
                }
            )
        }
    }

    fun submitRegister() {
        val current = _uiState.value
        if (current.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.register(
                fullName = current.fullName,
                username = current.username,
                email = current.email,
                boardName = current.boardName,
                password = current.password,
                confirmPassword = current.confirmPassword
            )
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            password = "",
                            confirmPassword = "",
                            errorMessage = null,
                            hasExistingAccounts = true
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Unable to create account."
                        )
                    }
                }
            )
        }
    }

    fun changePassword(
        userId: Long,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = authRepository.changePassword(userId, currentPassword, newPassword, confirmPassword)
            result.fold(
                onSuccess = { onResult(true, "Password updated successfully.") },
                onFailure = { onResult(false, it.message ?: "Could not update password.") }
            )
        }
    }

    fun updateProfile(
        userId: Long,
        fullName: String,
        boardName: String,
        onResult: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            val result = authRepository.updateProfile(userId, fullName, boardName)
            result.fold(
                onSuccess = { onResult(true, "Profile updated.") },
                onFailure = { onResult(false, it.message ?: "Could not update profile.") }
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        authRepository.setThemeMode(mode)
    }

    fun signOut() {
        authRepository.logout()
        _uiState.update {
            it.copy(
                activeTab = AuthTab.SIGN_IN,
                hasExistingAccounts = true,
                password = "",
                confirmPassword = "",
                errorMessage = null,
                statusMessage = "You have been signed out."
            )
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
