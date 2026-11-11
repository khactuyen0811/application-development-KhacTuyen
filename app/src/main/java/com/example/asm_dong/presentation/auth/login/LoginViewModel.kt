package com.example.asm_dong.presentation.auth.login

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.R
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.EducationLevel
import com.example.asm_dong.domain.model.ExplanationStyle
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel driving the login screen: input validation, sign in through the
 * [com.example.asm_dong.domain.repository.AuthRepository] and the resulting UI state.
 */
class LoginViewModel : ViewModel() {

    private val authRepository = ServiceLocator.authRepository

    private val _state = MutableStateFlow<UiState<User>>(UiState.Success(EMPTY_USER))
    private val _errors = MutableStateFlow(LoginFormErrors())

    /** Current submission state. */
    val state: StateFlow<UiState<User>> = _state.asStateFlow()

    /** Validation errors for the current form content. */
    val errors: StateFlow<LoginFormErrors> = _errors.asStateFlow()

    /**
     * Validates the form and signs the user in when everything is valid.
     *
     * @param email email address or username entered by the user.
     * @param password password entered by the user.
     * @param rememberMe true when the session should be remembered.
     */
    fun login(email: String, password: String, rememberMe: Boolean) {
        val validation = validate(email, password)
        _errors.value = validation
        if (validation.hasErrors()) return

        _state.value = UiState.Loading
        viewModelScope.launch {
            authRepository.login(email.trim(), password)
                .onSuccess { user -> _state.value = UiState.Success(user) }
                .onFailure { error ->
                    _state.value = UiState.Error(
                        error.message ?: LOGIN_FAILED
                    )
                }
        }
    }

    private fun validate(email: String, password: String): LoginFormErrors = LoginFormErrors(
        emailError = when {
            email.isBlank() -> R.string.auth_error_email_required
            !EMAIL_PATTERN.matches(email.trim()) -> R.string.auth_error_email_invalid
            else -> null
        },
        passwordError = if (password.isBlank()) {
            R.string.auth_error_password_required
        } else {
            null
        }
    )

    companion object {
        /** Generic message used when the repository fails without a message. */
        const val LOGIN_FAILED = "Sign in failed. Please try again."

        /** Simple but practical email validation pattern. */
        val EMAIL_PATTERN = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

        /** Placeholder user used before the first submission. */
        val EMPTY_USER = User(
            id = "",
            name = "",
            email = "",
            educationLevel = EducationLevel.HIGH_SCHOOL,
            subjects = emptyList(),
            explanationStyle = ExplanationStyle.DETAILED,
            xp = 0,
            level = 1,
            xpToNextLevel = 100,
            streakDays = 0
        )
    }
}

/**
 * Validation errors of the login form. A `null` field means the field is valid.
 *
 * @property emailError error resource for the email field.
 * @property passwordError error resource for the password field.
 */
data class LoginFormErrors(
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null
) {
    /** True when at least one field is invalid. */
    fun hasErrors(): Boolean = emailError != null || passwordError != null
}
