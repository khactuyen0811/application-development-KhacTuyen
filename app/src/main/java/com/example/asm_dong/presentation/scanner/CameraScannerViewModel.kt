package com.example.asm_dong.presentation.scanner

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Subjects the user can scan. The picker mirrors the mock subject catalogue.
 */
enum class ScanSubject(val labelRes: Int) {
    MATH(com.example.asm_dong.R.string.core_scanner_subject_math),
    PHYSICS(com.example.asm_dong.R.string.core_scanner_subject_physics),
    CHEMISTRY(com.example.asm_dong.R.string.core_scanner_subject_chemistry),
    ENGLISH(com.example.asm_dong.R.string.core_scanner_subject_english),
    LITERATURE(com.example.asm_dong.R.string.core_scanner_subject_literature)
}

/**
 * State of the simulated camera scanner: the selected subject, the grid and
 * flash toggles, the capture mode and the analysis progress.
 */
data class ScannerUiState(
    val subject: ScanSubject = ScanSubject.MATH,
    val gridVisible: Boolean = true,
    val flashEnabled: Boolean = false,
    val analyzing: Boolean = false,
    val mode: ScanMode = ScanMode.SINGLE
)

/** Capture modes offered by the scanner console. */
enum class ScanMode { SINGLE, MULTI, PAGE }

/**
 * ViewModel of the camera scanner screen. It owns the HUD toggles and simulates
 * the AI analysis step before the preview is opened.
 */
class CameraScannerViewModel : ViewModel() {

    private val _state = MutableStateFlow(ScannerUiState())
    val state: StateFlow<ScannerUiState> = _state.asStateFlow()

    /** Picks another subject from the bottom sheet. */
    fun selectSubject(subject: ScanSubject) {
        _state.value = _state.value.copy(subject = subject)
    }

    /** Toggles the 3x3 composition grid. */
    fun toggleGrid() {
        _state.value = _state.value.copy(gridVisible = !_state.value.gridVisible)
    }

    /** Toggles the flash light. */
    fun toggleFlash() {
        _state.value = _state.value.copy(flashEnabled = !_state.value.flashEnabled)
    }

    /** Switches the capture mode. */
    fun selectMode(mode: ScanMode) {
        _state.value = _state.value.copy(mode = mode)
    }

    /** Marks the scanner as analyzing the captured problem. */
    fun startAnalysis() {
        _state.value = _state.value.copy(analyzing = true)
    }
}
