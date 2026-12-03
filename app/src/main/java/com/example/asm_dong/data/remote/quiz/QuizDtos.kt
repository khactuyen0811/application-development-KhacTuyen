package com.example.asm_dong.data.remote.quiz

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/** Quiz payload returned by the backend. */
data class QuizDto(
    @SerializedName("_id") val id: String = "",
    val userId: String? = null,
    val basedOnQuestions: JsonElement? = null,
    val subject: String? = null,
    val questionCount: Int = 0,
    val questions: List<QuizQuestionDto> = emptyList(),
    val generatedAt: String? = null
)

/** Single quiz question returned by the backend (answer fields are stripped). */
data class QuizQuestionDto(
    val questionText: String = "",
    val type: String = "",
    val options: List<String> = emptyList(),
    @SerializedName("_id") val id: String? = null
)

/** Body sent to the quiz generation endpoint. */
data class AskGenerateRequest(
    val basedOnSubject: String,
    val questionCount: Int,
    val types: List<String>
)

/** Body sent when submitting a quiz attempt. */
data class AttemptRequest(
    val answers: List<AttemptAnswer>
)

/** One submitted answer identified by question index and option text. */
data class AttemptAnswer(
    val questionIndex: Int,
    val userAnswer: String
)

/** Graded attempt returned by the backend. */
data class AttemptResponse(
    val score: Int = 0,
    val totalQuestions: Int = 0,
    val accuracy: Int = 0,
    val feedback: List<AttemptFeedback> = emptyList(),
    val xpEarned: Int = 0,
    val streak: Int = 0
)

/** Per-question grading feedback. */
data class AttemptFeedback(
    val questionIndex: Int = 0,
    val isCorrect: Boolean = false,
    val correctAnswer: String = "",
    val explanation: String? = null
)
