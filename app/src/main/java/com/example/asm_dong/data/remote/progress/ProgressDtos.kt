package com.example.asm_dong.data.remote.progress

import com.example.asm_dong.data.remote.Pagination

/** Payload of `progress/dashboard`. */
data class DashboardDto(
    val totalQuestions: Int = 0,
    val subjectBreakdown: Map<String, Int> = emptyMap(),
    val quizAccuracy: Double = 0.0,
    val totalQuizzes: Int = 0,
    val timeSpentMinutes: Int = 0,
    val streak: Int = 0,
    val xp: Int = 0,
    val level: Int = 1,
    val weakSubjects: List<String> = emptyList()
)

/** Payload of `progress/insights`. */
data class InsightsDto(
    val insights: List<String> = emptyList()
)

/** Payload of `bookmarks`; only the pagination total is used by the home tile. */
data class BookmarkCountDto(
    val items: List<Any?> = emptyList(),
    val pagination: Pagination? = null
)
