package com.example.asm_dong.domain.model

/** Summary tiles shown on the home dashboard. */
data class DashboardStats(
    val questionsAsked: Int,
    val quizAccuracyPercent: Int,
    val minutesToday: Int,
    val bookmarks: Int
)
