package com.example.asm_dong.domain.repository

import com.example.asm_dong.domain.model.Quiz
import com.example.asm_dong.domain.model.QuizResult

/** Practice quiz generation and grading. */
interface QuizRepository {
    suspend fun generateQuiz(subjectName: String, difficulty: String, questionCount: Int, timerSeconds: Int): Quiz
    suspend fun getCurrentQuiz(): Quiz?
    suspend fun submitQuiz(userAnswers: Map<Int, Int>): QuizResult
    suspend fun getLastResult(): QuizResult?
}
