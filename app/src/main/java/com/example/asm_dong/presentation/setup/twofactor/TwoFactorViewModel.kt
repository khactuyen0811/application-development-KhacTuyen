package com.example.asm_dong.presentation.setup.twofactor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for the two-factor authentication (2FA) screen.
 *
 * Owns the six-digit OTP code, the resend countdown and the verification state.
 * The actual code check is delegated to [ServiceLocator.authRepository].
 */
class TwoFactorViewModel : ViewModel() {

    private val _code = MutableStateFlow("")
    val code: StateFlow<String> = _code.asStateFlow()

    private val _verifyState = MutableStateFlow<UiState<Unit>>(UiState.Success(Unit))
    val verifyState: StateFlow<UiState<Unit>> = _verifyState.asStateFlow()

    private val _events = Channel<TwoFactorEvent>(Channel.BUFFERED)
    val events: Flow<TwoFactorEvent> = _events.receiveAsFlow()

    private val _secondsLeft = MutableStateFlow(RESEND_SECONDS)
    val secondsLeft: StateFlow<Int> = _secondsLeft.asStateFlow()

    private var countdownJob: Job? = null

    init {
        startCountdown()
    }

    /** Updates the currently entered OTP code. */
    fun updateCode(value: String) {
        _code.value = value.filter { it.isDigit() }.take(OTP_LENGTH)
    }

    /** Starts a fresh resend countdown and requests a new code. */
    fun resendCode() {
        startCountdown()
    }

    /**
     * Verifies the entered OTP through the auth repository.
     * Emits [TwoFactorEvent.Verified] when the code is accepted.
     *
     * @param incompleteMessage message shown when the code is not 6 digits long.
     * @param genericMessage fallback message when the repository fails without a reason.
     */
    fun verifyCode(incompleteMessage: String, genericMessage: String) {
        val current = _code.value
        if (current.length != OTP_LENGTH) {
            _verifyState.value = UiState.Error(incompleteMessage)
            return
        }
        viewModelScope.launch {
            _verifyState.value = UiState.Loading
            ServiceLocator.authRepository.verifyOtp(current)
                .onSuccess {
                    _verifyState.value = UiState.Success(Unit)
                    _events.send(TwoFactorEvent.Verified)
                }
                .onFailure { error ->
                    _verifyState.value =
                        UiState.Error(error.message?.takeIf { it.isNotBlank() } ?: genericMessage)
                }
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        _secondsLeft.value = RESEND_SECONDS
        countdownJob = viewModelScope.launch {
            while (_secondsLeft.value > 0) {
                delay(1_000)
                _secondsLeft.value -= 1
            }
        }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val OTP_LENGTH = 6
        const val RESEND_SECONDS = 30
    }
}

/** One-shot events emitted by [TwoFactorViewModel]. */
sealed interface TwoFactorEvent {
    /** The OTP has been accepted; the screen can move on to personalization. */
    data object Verified : TwoFactorEvent
}
