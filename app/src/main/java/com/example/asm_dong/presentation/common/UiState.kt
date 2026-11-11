package com.example.asm_dong.presentation.common

/**
 * Generic UI state wrapper exposed by ViewModels via [kotlinx.coroutines.flow.StateFlow].
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
