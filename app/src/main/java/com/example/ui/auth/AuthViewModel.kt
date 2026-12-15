package com.example.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.UserRole
import com.example.data.model.UserSession
import com.example.data.repository.SarvXRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val rememberMe: Boolean = true,
    val savedLoginId: String = "",
    val backendUrl: String = "",
    val isTestingServer: Boolean = false,
    val serverTestMessage: String? = null
)

class AuthViewModel(private val repository: SarvXRepository) : ViewModel() {

    val sessionFlow: StateFlow<UserSession> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSession())

    val hasAdminAccount: StateFlow<Boolean> = repository.hasAdminAccountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.sessionManager.savedLoginIdFlow.collect { savedId ->
                _uiState.update { it.copy(savedLoginId = savedId) }
            }
        }
        viewModelScope.launch {
            repository.sessionManager.rememberMeFlow.collect { remember ->
                _uiState.update { it.copy(rememberMe = remember) }
            }
        }
        viewModelScope.launch {
            repository.backendUrlFlow.collect { url ->
                _uiState.update { it.copy(backendUrl = url) }
            }
        }
    }

    fun setRememberMe(remember: Boolean) {
        _uiState.update { it.copy(rememberMe = remember) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun createInitialAdmin(
        name: String,
        loginId: String,
        phone: String,
        password: String,
        onSuccess: (UserSession) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            repository.createInitialAdmin(name, loginId, phone, password).fold(
                onSuccess = { session ->
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(session)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to create Admin account."
                        )
                    }
                }
            )
        }
    }

    fun login(
        loginId: String,
        password: String,
        role: UserRole,
        rememberMe: Boolean,
        onSuccess: (UserSession) -> Unit
    ) {
        if (loginId.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter both ID and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val result = repository.login(loginId, password, role, rememberMe)
            result.fold(
                onSuccess = { session ->
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(session)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Authentication failed. Check credentials."
                        )
                    }
                }
            )
        }
    }

    fun requestPasswordReset(loginId: String, role: UserRole) {
        if (loginId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your Login ID first to request a password reset.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val res = repository.requestPasswordReset(loginId, role)
            res.fold(
                onSuccess = { msg ->
                    _uiState.update { it.copy(isLoading = false, infoMessage = msg) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Password reset request failed.")
                    }
                }
            )
        }
    }

    fun testAndSaveBackendUrl(candidateUrl: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            if (candidateUrl.isBlank()) {
                repository.saveBackendUrl("")
                _uiState.update {
                    it.copy(isTestingServer = false, serverTestMessage = "Switched to Built-in Local Enterprise mode.")
                }
                onSaved()
                return@launch
            }
            _uiState.update { it.copy(isTestingServer = true, serverTestMessage = null) }
            val testResult = repository.testBackendConnection(candidateUrl)
            testResult.fold(
                onSuccess = { msg ->
                    repository.saveBackendUrl(candidateUrl)
                    _uiState.update {
                        it.copy(
                            isTestingServer = false,
                            serverTestMessage = "Connected: $msg"
                        )
                    }
                    onSaved()
                },
                onFailure = { err ->
                    repository.saveBackendUrl(candidateUrl)
                    _uiState.update {
                        it.copy(
                            isTestingServer = false,
                            serverTestMessage = "URL saved. Verification note: ${err.message}"
                        )
                    }
                }
            )
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            onComplete()
        }
    }

    class Factory(private val repository: SarvXRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AuthViewModel(repository) as T
    }
}
