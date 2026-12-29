package com.syzygyhub.example.features.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.syzygyhub.example.demo.DemoAccount
import com.syzygyhub.example.features.auth.domain.AuthRepositoryProtocol
import com.syzygyhub.example.features.auth.domain.LoginError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: LoginError? = null,
    val hasDemoAccount: Boolean = false,
) {
    val isSubmitEnabled: Boolean
        get() = email.isNotBlank() && password.isNotEmpty() && !isLoading
}

/**
 * State of "Sign in". A successful login changes the session, which changes the screen.
 *
 * @param demoAccount What "Use the demo account" fills in; `null` when Demo mode is off.
 */
class LoginViewModel(
    private val auth: AuthRepositoryProtocol,
    private val demoAccount: DemoAccount? = null,
) : ViewModel() {
    /** Shown until a login fails for another reason: without a server address none can work. */
    private val standingError = LoginError.NOT_CONFIGURED.takeUnless { auth.isConfigured }
    private val _uiState = MutableStateFlow(LoginUiState(error = standingError, hasDemoAccount = demoAccount != null))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, error = standingError) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(password = password, error = standingError) }
    }

    fun onDemoAccountClicked() {
        val account = demoAccount ?: return
        _uiState.update { it.copy(email = account.email, password = account.password, error = standingError) }
    }

    fun onLoginClicked() {
        val state = _uiState.value
        if (!state.isSubmitEnabled) return
        _uiState.update { it.copy(isLoading = true, error = standingError) }

        viewModelScope.launch {
            val error = auth.login(state.email.trim(), state.password)
            _uiState.update {
                // The view model can outlive the screen, so the password is not kept after success.
                if (error == null) {
                    LoginUiState(hasDemoAccount = it.hasDemoAccount)
                } else {
                    it.copy(isLoading = false, error = error)
                }
            }
        }
    }
}
