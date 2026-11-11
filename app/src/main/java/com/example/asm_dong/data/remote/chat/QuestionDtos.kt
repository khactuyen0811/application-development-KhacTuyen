package com.example.asm_dong.data.remote.chat

import com.google.gson.annotations.SerializedName

/** One AI-answered question returned by the backend. */
data class QuestionDto(
    @SerializedName("_id") val id: String? = null,
    val userId: String? = null,
    val text: String? = null,
    val imageUrl: String? = null,
    val subject: String? = null,
    val difficultyLevel: String? = null,
    val answer: AnswerDto? = null,
    val isBookmarked: Boolean = false,
    val createdAt: String? = null
)

/** Rich answer payload attached to a [QuestionDto]. */
data class AnswerDto(
    val text: String? = null,
    val simplifiedExplanation: String? = null,
    val alternativeApproaches: List<String> = emptyList(),
    val keyConceptsSummary: String? = null,
    val commonMistakes: List<String> = emptyList(),
    val followUpQuestions: List<String> = emptyList()
)

/** Request body for `POST /questions`. */
data class AskRequest(val text: String)

/** Response payload for `POST /questions`. */
data class AskResponse(
    val question: QuestionDto? = null,
    val xpEarned: Int = 0
)
