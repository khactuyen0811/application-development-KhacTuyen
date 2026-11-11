package com.example.asm_dong.presentation.scanner

import androidx.lifecycle.ViewModel
import com.example.asm_dong.data.mock.MockData
import com.example.asm_dong.domain.model.ScanResult
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel of the scan solution preview. The scanning pipeline is still mocked,
 * so the analysis result comes from the shared mock dataset.
 */
class ScanPreviewViewModel : ViewModel() {

    private val _state = MutableStateFlow<UiState<ScanResult>>(UiState.Success(MockData.scanResult))
    val state: StateFlow<UiState<ScanResult>> = _state.asStateFlow()

    private val _bookmarked = MutableStateFlow(false)
    val bookmarked: StateFlow<Boolean> = _bookmarked.asStateFlow()

    /** Toggles the bookmark state of the current solution. */
    fun toggleBookmark() {
        _bookmarked.value = !_bookmarked.value
    }
}
