package com.example.angler.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.angler.auth.AuthRepository
import com.example.angler.auth.AuthResult
import com.example.angler.auth.AuthValidator
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    REGISTER,
    LOGIN
}

enum class AuthField {
    USERNAME,
    PASSWORD,
    REPEAT_PASSWORD
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.REGISTER,
    val username: String = "",
    val password: String = "",
    val repeatPassword: String = "",
    val fieldErrors: Map<AuthField, Int> = emptyMap(),
    val formError: Int? = null,
    val isLoading: Boolean = false,
    val passwordVisible: Boolean = false
)

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object SignedOut : AuthSessionState
    data class SignedIn(val user: FirebaseUser) : AuthSessionState
}

class AuthViewModel(
    private val repository: AuthRepository = AuthRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val editedFields = mutableSetOf<AuthField>()
    private var submitAttempted = false

    val authState: StateFlow<AuthSessionState> = repository.authState
        .map<FirebaseUser?, AuthSessionState> { user ->
            user?.let(AuthSessionState::SignedIn) ?: AuthSessionState.SignedOut
        }
        .onStart { emit(AuthSessionState.Loading) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AuthSessionState.Loading
        )

    fun onUsernameChange(username: String) {
        editedFields += AuthField.USERNAME
        updateField { it.copy(username = username, formError = null) }
    }

    fun onPasswordChange(password: String) {
        editedFields += AuthField.PASSWORD
        updateField { it.copy(password = password, formError = null) }
    }

    fun onRepeatChange(password: String) {
        editedFields += AuthField.REPEAT_PASSWORD
        updateField { it.copy(repeatPassword = password, formError = null) }
    }

    fun switchMode() {
        val current = _uiState.value
        _uiState.value = current.copy(
            mode = if (current.mode == AuthMode.REGISTER) AuthMode.LOGIN else AuthMode.REGISTER,
            password = "",
            repeatPassword = "",
            fieldErrors = emptyMap(),
            formError = null,
            isLoading = false,
            passwordVisible = false
        )
        editedFields.clear()
        submitAttempted = false
    }

    fun submit() {
        val current = _uiState.value
        if (current.isLoading) return

        submitAttempted = true
        val errors = validate(current)
        if (errors.isNotEmpty()) {
            _uiState.value = current.copy(fieldErrors = errors, formError = null)
            return
        }

        _uiState.value = current.copy(isLoading = true, fieldErrors = emptyMap(), formError = null)
        viewModelScope.launch {
            val result = when (current.mode) {
                AuthMode.REGISTER -> repository.register(current.username, current.password)
                AuthMode.LOGIN -> repository.login(current.username, current.password)
            }
            _uiState.update { state ->
                when (result) {
                    AuthResult.Success -> state.copy(isLoading = false)
                    is AuthResult.Error -> state.copy(
                        isLoading = false,
                        formError = result.message
                    )
                }
            }
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun logout() {
        // Clear the form before signing out so the login screen never renders a frame
        // with the previous user's credentials; the auth-state collector still resets
        // every other session-scoped ViewModel on the transition.
        resetSession()
        repository.logout()
    }

    /** Clears the form so the next user never sees the previous session's input. */
    fun resetSession() {
        _uiState.value = AuthUiState(mode = AuthMode.LOGIN)
        editedFields.clear()
        submitAttempted = false
    }

    private fun updateField(transform: (AuthUiState) -> AuthUiState) {
        _uiState.update { state ->
            val updated = transform(state)
            updated.copy(fieldErrors = visibleErrors(updated))
        }
    }

    private fun visibleErrors(state: AuthUiState): Map<AuthField, Int> {
        val allErrors = validate(state)
        return allErrors.filterKeys { submitAttempted || it in editedFields }
    }

    private fun validate(state: AuthUiState): Map<AuthField, Int> = buildMap {
        AuthValidator.usernameError(state.username)?.let { put(AuthField.USERNAME, it) }
        AuthValidator.passwordError(state.password)?.let { put(AuthField.PASSWORD, it) }
        if (state.mode == AuthMode.REGISTER) {
            AuthValidator.repeatPasswordError(state.password, state.repeatPassword)
                ?.let { put(AuthField.REPEAT_PASSWORD, it) }
        }
    }
}
