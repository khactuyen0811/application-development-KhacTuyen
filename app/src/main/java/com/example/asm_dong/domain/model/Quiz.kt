package com.example.asm_dong.domain.model

data class Quiz(
    val id: String,
    val subjectName: String,
    val difficulty: String,
    val questions: List<QuizQuestion>,
    val timerSeconds: Int,
    val xpReward: Int
)
