package com.example.asm_dong.presentation.gamification.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.LeaderboardEntry
import com.example.asm_dong.domain.repository.GamificationRepository
import com.example.asm_dong.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Scope filter applied to the leaderboard list. */
enum class LeaderboardScope(val label: String) {
    GLOBAL("Global"),
    FRIENDS("Friends"),
    SCHOOL("School")
}

/**
 * Everything the leaderboard screen renders for the currently selected scope.
 */
data class LeaderboardUiState(
    val scope: LeaderboardScope = LeaderboardScope.GLOBAL,
    val podium: List<LeaderboardEntry> = emptyList(),
    val rows: List<LeaderboardEntry> = emptyList(),
    val currentUser: LeaderboardEntry? = null,
    val currentUserStreakDays: Int = 0,
    val countdown: String = "2d 14h 22m",
    val week: Int = 14
)

/**
 * Loads the leaderboard and re-computes the podium, the rank list and the
 * highlighted current-user row whenever the scope filter changes.
 */
class LeaderboardViewModel(
    private val gamificationRepository: GamificationRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _content = MutableStateFlow(LeaderboardUiState())
    val content: StateFlow<LeaderboardUiState> = _content.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var allEntries: List<LeaderboardEntry> = emptyList()
    private var scope: LeaderboardScope = LeaderboardScope.GLOBAL
    private var streakDays: Int = 0

    init {
        load()
    }

    /** Reloads the leaderboard from the repository. */
    fun load() {
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                allEntries = gamificationRepository.getLeaderboard()
                streakDays = userRepository.getUser().streakDays
                publish(scope)
            } catch (error: Exception) {
                _errorMessage.value = error.message ?: "Unable to load leaderboard"
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Switches the scope filter and republishes the derived lists. */
    fun selectScope(newScope: LeaderboardScope) {
        if (scope == newScope) return
        scope = newScope
        publish(newScope)
    }

    private fun publish(selectedScope: LeaderboardScope) {
        val scoped = scopeFilter(allEntries, selectedScope)
        val currentUser = scoped.firstOrNull { it.isCurrentUser }
        val others = scoped.filter { !it.isCurrentUser }
        val podium = others.take(3)
        val rest = others.drop(3)
        // The current-user highlight row is pinned in the middle of the visible list.
        val rows = if (currentUser != null) {
            val middle = rest.size / 2
            rest.take(middle) + currentUser + rest.drop(middle)
        } else {
            rest
        }
        _content.value = LeaderboardUiState(
            scope = selectedScope,
            podium = podium,
            rows = rows,
            currentUser = currentUser,
            currentUserStreakDays = streakDays
        )
    }

    private fun scopeFilter(
        entries: List<LeaderboardEntry>,
        selectedScope: LeaderboardScope
    ): List<LeaderboardEntry> = when (selectedScope) {
        LeaderboardScope.GLOBAL -> entries
        LeaderboardScope.FRIENDS -> entries.filter { it.rank <= 6 || it.isCurrentUser }
        LeaderboardScope.SCHOOL -> entries.filter { it.rank <= 3 || it.rank in 7..9 || it.isCurrentUser }
    }

    companion object {
        /** Factory bound to the manual service locator. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                LeaderboardViewModel(
                    gamificationRepository = ServiceLocator.gamificationRepository,
                    userRepository = ServiceLocator.userRepository
                )
            }
        }
    }
}
