package com.example.asm_dong.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.GamificationRepository
import com.example.asm_dong.domain.repository.ProgressRepository
import com.example.asm_dong.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Aggregate payload rendered by the profile screen.
 */
data class ProfileUiState(
    val user: User? = null,
    val unlockedBadges: Int = 0,
    val totalBadges: Int = 0,
    val questionsAsked: Int = 0,
    val accuracyPercent: Int = 0,
    val tierName: String = "Super Scholar"
)

/**
 * Loads the current user profile, badge counters and study statistics.
 */
class ProfileViewModel(
    private val userRepository: UserRepository,
    private val gamificationRepository: GamificationRepository,
    private val progressRepository: ProgressRepository
) : ViewModel() {

    private val _content = MutableStateFlow(ProfileUiState())
    val content: StateFlow<ProfileUiState> = _content.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        load()
    }

    /** Reloads the profile data. */
    fun load() {
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val user = userRepository.getUser()
                val badges = gamificationRepository.getBadges()
                val stats = progressRepository.getDashboardStats()
                _content.value = ProfileUiState(
                    user = user,
                    unlockedBadges = badges.count { it.unlocked },
                    totalBadges = badges.size,
                    questionsAsked = stats.questionsAsked,
                    accuracyPercent = stats.quizAccuracyPercent,
                    tierName = tierFor(user.level)
                )
            } catch (error: Exception) {
                _errorMessage.value = error.message ?: "Unable to load profile"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Updates the current user's display name. */
    fun updateName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val current = userRepository.getUser()
                userRepository.updateUser(current.copy(name = trimmed))
                load()
            } catch (error: Exception) {
                _errorMessage.value = error.message ?: "Unable to update name"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun tierFor(level: Int): String = when {
        level >= 7 -> "Grand Scholar"
        level >= 4 -> "Super Scholar"
        level >= 2 -> "Rising Scholar"
        else -> "Novice Scholar"
    }

    companion object {
        /** Factory bound to the manual service locator. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    userRepository = ServiceLocator.userRepository,
                    gamificationRepository = ServiceLocator.gamificationRepository,
                    progressRepository = ServiceLocator.progressRepository
                )
            }
        }
    }
}
