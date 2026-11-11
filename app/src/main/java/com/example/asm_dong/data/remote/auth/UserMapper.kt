package com.example.asm_dong.data.remote.auth

import com.example.asm_dong.domain.model.EducationLevel
import com.example.asm_dong.domain.model.ExplanationStyle
import com.example.asm_dong.domain.model.User

private val XP_THRESHOLDS = listOf(0, 100, 250, 500, 900, 1500, 2100, 2800, 3600, 4500)

/** Maps a backend [UserDto] to the domain [User] model. */
fun UserDto.toDomain(): User = User(
    id = id,
    name = name,
    email = email,
    educationLevel = educationLevel.toEducationLevel(),
    subjects = subjects,
    explanationStyle = explanationStyle.toExplanationStyle(),
    xp = xp,
    level = level,
    xpToNextLevel = xpToNextLevel(xp, level),
    streakDays = streak,
    avatarUrl = avatar,
    theme = theme
)

/** Maps a domain education level to its backend value. */
fun EducationLevel.toApi(): String = when (this) {
    EducationLevel.MIDDLE_SCHOOL -> "middle_school"
    EducationLevel.HIGH_SCHOOL -> "high_school"
    EducationLevel.UNIVERSITY -> "university"
}

/** Maps a domain explanation style to its backend value. */
fun ExplanationStyle.toApi(): String = when (this) {
    ExplanationStyle.SHORT -> "short"
    ExplanationStyle.DETAILED -> "detailed"
    ExplanationStyle.CONCEPTUAL -> "step_by_step"
}

/** Maps the user's explanation style to its backend value. */
fun User.toExplanationStyleApi(): String = explanationStyle.toApi()

private fun String?.toEducationLevel(): EducationLevel = when (this) {
    "middle_school" -> EducationLevel.MIDDLE_SCHOOL
    "university" -> EducationLevel.UNIVERSITY
    else -> EducationLevel.HIGH_SCHOOL
}

private fun String?.toExplanationStyle(): ExplanationStyle = when (this) {
    "short" -> ExplanationStyle.SHORT
    "step_by_step" -> ExplanationStyle.CONCEPTUAL
    else -> ExplanationStyle.DETAILED
}

private fun xpToNextLevel(xp: Int, level: Int): Int =
    XP_THRESHOLDS.firstOrNull { it > xp } ?: (100 * level)
