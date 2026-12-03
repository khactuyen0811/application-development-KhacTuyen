package com.example.asm_dong.data.catalog

import com.example.asm_dong.domain.model.Subject

/** Static catalogue of subjects offered by the app. */
object SubjectCatalog {
    val subjects: List<Subject> = listOf(
        Subject("math", "Math", "calculate", 20),
        Subject("physics", "Physics", "science", 10),
        Subject("chemistry", "Chemistry", "experiment", 8),
        Subject("english", "English", "translate", 12),
        Subject("literature", "Literature", "auto_stories", 6),
        Subject("history", "History", "history_edu", 4)
    )
}
