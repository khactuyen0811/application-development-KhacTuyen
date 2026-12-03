package com.example.asm_dong.presentation.practice.taking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.Quiz
import com.example.asm_dong.domain.model.QuizQuestion
import com.example.asm_dong.domain.model.QuizResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel of the active quiz session.
 *
 * It exposes the loaded [Quiz], the current question, the selected answers and
 * a live countdown. When the countdown reaches zero the quiz is submitted
 * automatically.
 */
class QuizTakingViewModel : ViewModel() {

    private val quizRepository = ServiceLocator.quizRepository

    private val _quiz = MutableStateFlow<Quiz?>(null)
    val quiz = _quiz.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex = _currentIndex.asStateFlow()

    private val _answers = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val answers = _answers.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(0)
    val remainingSeconds = _remainingSeconds.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting = _isSubmitting.asStateFlow()

    private val _isFinished = MutableStateFlow(false)
    val isFinished = _isFinished.asStateFlow()

    private val _result = MutableSharedFlow<QuizResult>(extraBufferCapacity = 1)
    val result = _result.asSharedFlow()

    private val _level = MutableStateFlow<Int?>(null)
    val level = _level.asStateFlow()

    private var timerJob: Job? = null

    init {
        loadQuiz()
        loadUserLevel()
    }

    private fun loadUserLevel() {
        viewModelScope.launch {
            runCatching { ServiceLocator.userRepository.getUser().level }
                .onSuccess { _level.value = it }
        }
    }

    /**
     * Loads the active quiz from the repository and starts the countdown.
     */
    fun loadQuiz() {
        viewModelScope.launch {
            val loaded = quizRepository.getCurrentQuiz() ?: return@launch
            _quiz.value = loaded
            _currentIndex.value = 0
            _answers.value = emptyMap()
            _remainingSeconds.value = loaded.timerSeconds
            startTimer()
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_remainingSeconds.value > 0 && !_isFinished.value) {
                delay(1000)
                _remainingSeconds.value = _remainingSeconds.value - 1
            }
            if (_remainingSeconds.value <= 0 && !_isFinished.value) {
                submitQuiz()
            }
        }
    }

    /**
     * Currently displayed question, or null when the quiz is not loaded yet.
     */
    fun currentQuestion(): QuizQuestion? {
        val quiz = _quiz.value ?: return null
        return quiz.questions.getOrNull(_currentIndex.value)
    }

    /**
     * Total number of questions of the loaded quiz.
     */
    fun totalQuestions(): Int = _quiz.value?.questions?.size ?: 0

    /**
     * Stores the answer chosen for the given question.
     */
    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        _answers.value = _answers.value.toMutableMap().apply { put(questionIndex, optionIndex) }
    }

    /**
     * Moves to the next question, or submits the quiz when the last one is reached.
     */
    fun goNext() {
        val total = totalQuestions()
        if (_currentIndex.value < total - 1) {
            _currentIndex.value = _currentIndex.value + 1
        } else {
            submitQuiz()
        }
    }

    /**
     * Moves to the previous question, if any.
     */
    fun goPrevious() {
        if (_currentIndex.value > 0) {
            _currentIndex.value = _currentIndex.value - 1
        }
    }

    /**
     * Grades the session and emits the result for navigation.
     */
    fun submitQuiz() {
        if (_isSubmitting.value || _isFinished.value) return
        _isSubmitting.value = true
        timerJob?.cancel()
        viewModelScope.launch {
            runCatching { quizRepository.submitQuiz(_answers.value) }
                .onSuccess { quizResult ->
                    _isSubmitting.value = false
                    _isFinished.value = true
                    _result.tryEmit(quizResult)
                }
                .onFailure {
                    _isSubmitting.value = false
                }
        }
    }
}
