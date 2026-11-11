package com.example.asm_dong.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.AuthRepository
import com.example.asm_dong.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * User preference toggles persisted for the session.
 */
data class SettingsPreferences(
    val dailyNotifications: Boolean = true,
    val studyReminders: Boolean = true,
    val resultNotifications: Boolean = true,
    val theme: String = "Light"
)

/**
 * One-off events emitted by the settings screen.
 */
sealed interface SettingsEvent {
    /** The AI chat history has been cleared. */
    data object ChatHistoryCleared : SettingsEvent

    /** The user has been logged out. */
    data object LoggedOut : SettingsEvent
}

/**
 * Loads the account information and owns the notification switches and the
 * clear-history / logout actions.
 */
class SettingsViewModel(
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _preferences = MutableStateFlow(SettingsPreferences())
    val preferences: StateFlow<SettingsPreferences> = _preferences.asStateFlow()

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    init {
        loadUser()
    }

    /** Loads the signed-in user. */
    fun loadUser() {
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                _user.value = userRepository.getUser()
            } catch (error: Exception) {
                _errorMessage.value = error.message ?: "Unable to load account"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Toggles the daily practice notification. */
    fun setDailyNotifications(enabled: Boolean) {
        _preferences.value = _preferences.value.copy(dailyNotifications = enabled)
    }

    /** Toggles the study reminder notification. */
    fun setStudyReminders(enabled: Boolean) {
        _preferences.value = _preferences.value.copy(studyReminders = enabled)
    }

    /** Toggles the result / weekly report notification. */
    fun setResultNotifications(enabled: Boolean) {
        _preferences.value = _preferences.value.copy(resultNotifications = enabled)
    }

    /** Cycles through the available themes. */
    fun cycleTheme() {
        val next = when (_preferences.value.theme) {
            "Light" -> "Dark"
            "Dark" -> "System"
            else -> "Light"
        }
        _preferences.value = _preferences.value.copy(theme = next)
    }

    /** Clears the AI chat history and emits a confirmation event. */
    fun clearChatHistory() {
        viewModelScope.launch {
            _events.emit(SettingsEvent.ChatHistoryCleared)
        }
    }

    /** Logs the user out and emits a confirmation event. */
    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _events.emit(SettingsEvent.LoggedOut)
        }
    }

    companion object {
        /** Factory bound to the manual service locator. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SettingsViewModel(
                    userRepository = ServiceLocator.userRepository,
                    authRepository = ServiceLocator.authRepository
                )
            }
        }
    }
}
