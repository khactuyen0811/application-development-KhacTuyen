package com.example.asm_dong.domain.model

enum class ChatSender { USER, AI }

/**
 * One message in the AI mentor conversation. AI messages may carry a rich answer
 * card (final answer, step-by-step breakdown, follow-up suggestions).
 */
data class ChatMessage(
    val id: String,
    val sender: ChatSender,
    val text: String,
    val timestamp: String,
    val finalAnswer: String? = null,
    val steps: List<String> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val confidence: Int? = null
)
