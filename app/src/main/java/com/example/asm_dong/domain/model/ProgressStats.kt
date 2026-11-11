package com.example.asm_dong.domain.model

data class DailyStudy(
    val dayLabel: String,
    val minutes: Int
)

data class SubjectShare(
    val subjectName: String,
    val percent: Int
)

data class ProgressStats(
    val weeklyStudyMinutes: List<DailyStudy>,
    val totalStudyMinutes: Int,
    val weeklyGoalMinutes: Int,
    val goalPercent: Int,
    val subjectBreakdown: List<SubjectShare>,
    val quizAccuracyPercent: Int
)
