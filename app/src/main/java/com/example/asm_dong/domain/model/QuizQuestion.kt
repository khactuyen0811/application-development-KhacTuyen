package com.example.asm_dong.domain.model

enum class QuestionType(val label: String) {
    MULTIPLE_CHOICE("Multiple Choice"),
    SHORT_ANSWER("Short Answer"),
    FILL_IN_BLANK("Fill in the Blank")
}

data class QuizQuestion(
    val index: Int,
    val type: QuestionType,
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)
