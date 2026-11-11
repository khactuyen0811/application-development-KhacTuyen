package com.example.asm_dong.presentation.auth.splash

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.example.asm_dong.R
import com.example.asm_dong.data.remote.TokenStore
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel for the splash screen. Exposes the initialisation status which is
 * rendered as a progress bar plus a status message.
 */
class SplashViewModel : ViewModel() {

    private val _state = MutableStateFlow<UiState<SplashStatus>>(UiState.Loading)

    /** Current splash status. */
    val state: StateFlow<UiState<SplashStatus>> = _state.asStateFlow()

    init {
        _state.value = UiState.Success(SplashStatus(PROGRESS, STAGE_MESSAGES.first()))
    }

    /**
     * Advances the splash progress to the given stage.
     *
     * @param stage zero based index of the stage to show.
     */
    fun advanceTo(stage: Int) {
        val clamped = stage.coerceIn(0, STAGE_MESSAGES.lastIndex)
        val progress = (PROGRESS + PROGRESS_STEP * clamped).coerceAtMost(100)
        _state.value = UiState.Success(SplashStatus(progress, STAGE_MESSAGES[clamped]))
    }

    /** True when a stored session can skip the onboarding flow. */
    suspend fun isLoggedIn(): Boolean = TokenStore.isLoggedIn()

    companion object {
        /** Initial progress percentage. */
        const val PROGRESS = 35

        /** Progress increment applied on every stage change. */
        const val PROGRESS_STEP = 30

        /** Status messages for each bootstrap stage. */
        val STAGE_MESSAGES = listOf(
            R.string.auth_splash_status_initializing,
            R.string.auth_splash_status_optimizing,
            R.string.auth_splash_status
        )
    }
}

/**
 * Immutable snapshot of the splash screen status.
 *
 * @property progress percentage of the loading track, 0..100.
 * @property messageRes string resource describing the current stage.
 */
data class SplashStatus(
    val progress: Int,
    @StringRes val messageRes: Int
)
