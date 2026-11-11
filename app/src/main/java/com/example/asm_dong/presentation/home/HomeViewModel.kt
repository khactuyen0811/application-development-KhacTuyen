package com.example.asm_dong.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.data.mock.MockData
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.DashboardStats
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Everything the home dashboard renders: the signed-in user, the dashboard tiles
 * and the time-of-day greeting.
 */
data class HomeUiData(
    val user: User,
    val stats: DashboardStats,
    val greeting: Greeting
)

/** Time-of-day buckets used for the dashboard greeting line. */
enum class Greeting { MORNING, AFTERNOON, EVENING }

/**
 * ViewModel of the Home dashboard. Loads the mock user profile together with the
 * dashboard statistics exposed by [com.example.asm_dong.domain.repository.ProgressRepository].
 */
class HomeViewModel : ViewModel() {

    private val _state = MutableStateFlow<UiState<HomeUiData>>(UiState.Loading)
    val state: StateFlow<UiState<HomeUiData>> = _state.asStateFlow()

    init {
        load()
    }

    /** Reloads the dashboard content. */
    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            runCatching {
                val stats = ServiceLocator.progressRepository.getDashboardStats()
                HomeUiData(
                    user = MockData.currentUser,
                    stats = stats,
                    greeting = greetingForNow()
                )
            }.onSuccess { data ->
                _state.value = UiState.Success(data)
            }.onFailure { error ->
                _state.value = UiState.Error(error.message ?: "Unable to load dashboard")
            }
        }
    }

    private fun greetingForNow(): Greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> Greeting.MORNING
        in 12..17 -> Greeting.AFTERNOON
        else -> Greeting.EVENING
    }
}
