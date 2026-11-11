package com.example.asm_dong.presentation.practice.generator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.data.mock.MockData
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.Quiz
import com.example.asm_dong.domain.model.Subject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Difficulty tiers offered by the practice generator.
 *
 * [apiValue] is the value forwarded to the quiz repository, while the friendly
 * label is resolved in the UI layer.
 */
enum class Difficulty(val apiValue: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

/**
 * ViewModel of the AI practice quiz generator.
 *
 * It keeps the current generator configuration (subject, topic, difficulty,
 * question count and timer) and asks [com.example.asm_dong.domain.repository.QuizRepository]
 * to build a new quiz.
 */
class PracticeGeneratorViewModel : ViewModel() {

    private val quizRepository = ServiceLocator.quizRepository

    /** Subjects offered as selectable pills. */
    val subjects: List<Subject> = MockData.subjects

    /** Focus topics offered for the selected subject. */
    val topics: List<String> = listOf(
        "Derivatives & Integrals",
        "Conic Sections",
        "Complex Numbers",
        "Probability"
    )

    private val _selectedSubject = MutableStateFlow(subjects.first().name)
    val selectedSubject = _selectedSubject.asStateFlow()

    private val _selectedTopic = MutableStateFlow(topics.first())
    val selectedTopic = _selectedTopic.asStateFlow()

    private val _difficulty = MutableStateFlow(Difficulty.MEDIUM)
    val difficulty = _difficulty.asStateFlow()

    private val _questionCount = MutableStateFlow(10)
    val questionCount = _questionCount.asStateFlow()

    private val _timerMinutes = MutableStateFlow(15)
    val timerMinutes = _timerMinutes.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating = _isGenerating.asStateFlow()

    private val _generatedQuiz = MutableSharedFlow<Quiz>(extraBufferCapacity = 1)
    val generatedQuiz = _generatedQuiz.asSharedFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    fun selectSubject(name: String) {
        _selectedSubject.value = name
    }

    fun selectTopic(topic: String) {
        _selectedTopic.value = topic
    }

    fun selectDifficulty(value: Difficulty) {
        _difficulty.value = value
    }

    fun selectQuestionCount(count: Int) {
        _questionCount.value = count
    }

    fun selectTimerMinutes(minutes: Int) {
        _timerMinutes.value = minutes
    }

    fun consumeError() {
        _errorMessage.value = null
    }

    /**
     * Requests a freshly generated quiz for the current configuration.
     */
    fun generateQuiz() {
        if (_isGenerating.value) return
        _isGenerating.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            runCatching {
                quizRepository.generateQuiz(
                    subjectName = _selectedSubject.value,
                    difficulty = _difficulty.value.apiValue,
                    questionCount = _questionCount.value,
                    timerSeconds = _timerMinutes.value * 60
                )
            }.onSuccess { quiz ->
                _isGenerating.value = false
                _generatedQuiz.tryEmit(quiz)
            }.onFailure { error ->
                _isGenerating.value = false
                _errorMessage.value = error.message
            }
        }
    }
}
