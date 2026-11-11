package com.example.asm_dong.presentation.auth.register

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
 * ViewModel driving the registration form: input validation, submission to the
 * [com.example.asm_dong.domain.repository.AuthRepository] and the resulting UI state.
 */
class RegisterViewModel : ViewModel() {

    private val authRepository = ServiceLocator.authRepository

    private val _state = MutableStateFlow<UiState<User>>(UiState.Success(EMPTY_USER))
    private val _errors = MutableStateFlow(RegisterFormErrors())

    /** Current submission state. */
    val state: StateFlow<UiState<User>> = _state.asStateFlow()

    /** Validation errors for the current form content. */
    val errors: StateFlow<RegisterFormErrors> = _errors.asStateFlow()

    /**
     * Validates the form and registers the user when everything is valid.
     *
     * @param name full name entered by the user.
     * @param email email address entered by the user.
     * @param password password entered by the user.
     * @param confirmPassword repeated password entered by the user.
     * @param termsAccepted true when the terms checkbox is ticked.
     */
    fun register(
        name: String,
        email: String,
        password: String,
        confirmPassword: String,
        termsAccepted: Boolean
    ) {
        val validation = validate(name, email, password, confirmPassword, termsAccepted)
        _errors.value = validation
        if (validation.hasErrors()) return

        _state.value = UiState.Loading
        viewModelScope.launch {
            authRepository.register(name.trim(), email.trim(), password)
                .onSuccess { user -> _state.value = UiState.Success(user) }
                .onFailure { error ->
                    _state.value = UiState.Error(
                        error.message ?: REGISTRATION_FAILED
                    )
                }
        }
    }

    private fun validate(
        name: String,
        email: String,
        password: String,
        confirmPassword: String,
        termsAccepted: Boolean
    ): RegisterFormErrors = RegisterFormErrors(
        nameError = if (name.isBlank()) R.string.auth_error_name_required else null,
        emailError = when {
            email.isBlank() -> R.string.auth_error_email_required
            !EMAIL_PATTERN.matches(email.trim()) -> R.string.auth_error_email_invalid
            else -> null
        },
        passwordError = when {
            password.isBlank() -> R.string.auth_error_password_required
            password.length < MIN_PASSWORD_LENGTH -> R.string.auth_error_password_short
            else -> null
        },
        confirmError = when {
            confirmPassword.isBlank() -> R.string.auth_error_password_required
            confirmPassword != password -> R.string.auth_error_password_mismatch
            else -> null
        },
        termsError = if (!termsAccepted) R.string.auth_error_terms_required else null
    )

    companion object {
        /** Minimum accepted password length. */
        const val MIN_PASSWORD_LENGTH = 8

        /** Generic message used when the repository fails without a message. */
        const val REGISTRATION_FAILED = "Registration failed. Please try again."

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
 * Validation errors of the registration form. A `null` field means the field is valid.
 *
 * @property nameError error resource for the name field.
 * @property emailError error resource for the email field.
 * @property passwordError error resource for the password field.
 * @property confirmError error resource for the confirmation field.
 * @property termsError error resource for the terms checkbox.
 */
data class RegisterFormErrors(
    @StringRes val nameError: Int? = null,
    @StringRes val emailError: Int? = null,
    @StringRes val passwordError: Int? = null,
    @StringRes val confirmError: Int? = null,
    @StringRes val termsError: Int? = null
) {
    /** True when at least one field is invalid. */
    fun hasErrors(): Boolean =
        nameError != null || emailError != null || passwordError != null ||
            confirmError != null || termsError != null
}
