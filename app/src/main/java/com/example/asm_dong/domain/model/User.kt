package com.example.asm_dong.domain.model

/** High-level education stage selected during personalization. */
enum class EducationLevel(val label: String) {
    MIDDLE_SCHOOL("Middle School"),
    HIGH_SCHOOL("High School"),
    UNIVERSITY("University")
}

/** How the AI mentor explains answers. */
enum class ExplanationStyle(val label: String, val description: String) {
    SHORT("Short & Simple", "Quick answers for fast review sessions"),
    DETAILED("Detailed & Step-by-step", "Full walkthroughs with numbered steps"),
    CONCEPTUAL("Concept-first", "Explain the underlying idea before solving")
}

data class User(
    val id: String,
    val name: String,
    val email: String,
    val educationLevel: EducationLevel,
    val subjects: List<String>,
    val explanationStyle: ExplanationStyle,
    val xp: Int,
    val level: Int,
    val xpToNextLevel: Int,
    val streakDays: Int,
    val avatarUrl: String? = null,
    val theme: String = "default"
)
