package com.example.asm_dong.presentation.practice.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.QuizResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel of the quiz result screen.
 *
 * It loads the last graded result from the repository.
 */
class QuizResultViewModel : ViewModel() {

    private val quizRepository = ServiceLocator.quizRepository

    private val _result = MutableStateFlow<QuizResult?>(null)
    val result = _result.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    init {
        loadResult()
    }

    /**
     * Loads the most recent quiz result.
     */
    fun loadResult() {
        viewModelScope.launch {
            val loaded = quizRepository.getLastResult()
            if (loaded == null) {
                _errorMessage.value = "No quiz result available. Please take a quiz first."
            } else {
                _result.value = loaded
            }
            _isLoading.value = false
        }
    }
}
