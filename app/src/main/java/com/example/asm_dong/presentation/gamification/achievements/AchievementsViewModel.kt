package com.example.asm_dong.presentation.gamification.achievements

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.Badge
import com.example.asm_dong.domain.model.BadgeCategory
import com.example.asm_dong.domain.repository.GamificationRepository
import com.example.asm_dong.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Snapshot of everything the achievements screen renders.
 */
data class AchievementsUiState(
    val badges: List<Badge> = emptyList(),
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
    val level: Int = 1,
    val xp: Int = 0,
    val xpToNextLevel: Int = 100,
    val rewardXp: Int = 0
)

/**
 * Loads badges plus the current level/XP progress and applies the category filter.
 */
class AchievementsViewModel(
    private val gamificationRepository: GamificationRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _content = MutableStateFlow(AchievementsUiState())
    val content: StateFlow<AchievementsUiState> = _content.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _selectedCategory = MutableStateFlow<BadgeCategory?>(null)
    val selectedCategory: StateFlow<BadgeCategory?> = _selectedCategory.asStateFlow()

    private var allBadges: List<Badge> = emptyList()

    init {
        load()
    }

    /** Reloads badges and the level tracker from the repositories. */
    fun load() {
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            runCatching {
                val badges = gamificationRepository.getBadges()
                val user = userRepository.getUser()
                allBadges = badges
                AchievementsUiState(
                    badges = filter(badges, _selectedCategory.value),
                    unlockedCount = badges.count { it.unlocked },
                    totalCount = badges.size,
                    level = user.level,
                    xp = user.xp,
                    xpToNextLevel = user.xpToNextLevel,
                    rewardXp = badges.filter { it.unlocked }.sumOf { it.target * 5 }
                )
            }.onSuccess { data ->
                _content.value = data
            }.onFailure { error ->
                _errorMessage.value = error.message ?: "Unable to load achievements"
            }
            _isLoading.value = false
        }
    }

    /** Selects the badge category filter; `null` means "All". */
    fun selectCategory(category: BadgeCategory?) {
        if (_selectedCategory.value == category) return
        _selectedCategory.value = category
        _content.value = _content.value.copy(badges = filter(allBadges, category))
    }

    private fun filter(badges: List<Badge>, category: BadgeCategory?): List<Badge> =
        if (category == null) badges else badges.filter { it.category == category }

    companion object {
        /** Factory bound to the manual service locator. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AchievementsViewModel(
                    gamificationRepository = ServiceLocator.gamificationRepository,
                    userRepository = ServiceLocator.userRepository
                )
            }
        }
    }
}
