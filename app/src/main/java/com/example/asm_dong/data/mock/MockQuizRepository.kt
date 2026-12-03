package com.example.asm_dong.data.mock

import com.example.asm_dong.domain.model.Quiz
import com.example.asm_dong.domain.model.QuizResult
import com.example.asm_dong.domain.repository.QuizRepository
import kotlinx.coroutines.delay

/** Mock quiz engine. Holds the active quiz and the last graded result in memory. */
class MockQuizRepository : QuizRepository {

    var currentQuiz: Quiz? = null
    var lastResult: QuizResult? = null

    override suspend fun generateQuiz(
        subjectName: String,
        difficulty: String,
        questionCount: Int,
        timerSeconds: Int
    ): Quiz {
        delay(900)
        val questions = MockData.sampleQuiz.questions.take(questionCount)
        val quiz = MockData.sampleQuiz.copy(
            subjectName = subjectName,
            difficulty = difficulty,
            timerSeconds = timerSeconds,
            questions = questions
        )
        currentQuiz = quiz
        return quiz
    }

    override suspend fun getCurrentQuiz(): Quiz? {
        delay(200)
        return currentQuiz ?: MockData.sampleQuiz
    }

    override suspend fun submitQuiz(userAnswers: Map<Int, Int>): QuizResult {
        delay(800)
        val quiz = currentQuiz ?: MockData.sampleQuiz
        val breakdown = quiz.questions.map { question ->
            val chosen = userAnswers[question.index]
            val isCorrect = chosen != null && chosen == question.correctIndex
            com.example.asm_dong.domain.model.QuestionFeedback(
                index = question.index,
                isCorrect = isCorrect,
                userAnswer = chosen?.let { question.options.getOrNull(it) } ?: "—",
                correctAnswer = question.options[question.correctIndex],
                explanation = question.explanation
            )
        }
        val correct = breakdown.count { it.isCorrect }
        val result = QuizResult(
            correctCount = correct,
            totalQuestions = quiz.questions.size,
            subjectName = quiz.subjectName,
            accuracyPercent = if (quiz.questions.isEmpty()) 0 else correct * 100 / quiz.questions.size,
            timeSpentSeconds = 522,
            xpEarned = quiz.xpReward,
            currentStreakDays = MockData.currentUser.streakDays,
            breakdown = breakdown
        )
        lastResult = result
        return result
    }

    override suspend fun getLastResult(): QuizResult? {
        delay(200)
        return lastResult ?: MockData.sampleQuizResult
    }
}
