package com.example.asm_dong.domain.model

data class QuestionFeedback(
    val index: Int,
    val isCorrect: Boolean,
    val userAnswer: String,
    val correctAnswer: String,
    val explanation: String
)

data class QuizResult(
    val correctCount: Int,
    val totalQuestions: Int,
    val subjectName: String,
    val accuracyPercent: Int,
    val timeSpentSeconds: Int,
    val xpEarned: Int,
    val currentStreakDays: Int,
    val breakdown: List<QuestionFeedback>
)
