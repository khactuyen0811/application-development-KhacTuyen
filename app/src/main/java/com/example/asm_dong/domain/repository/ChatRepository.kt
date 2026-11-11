package com.example.asm_dong.domain.repository

import com.example.asm_dong.domain.model.ChatMessage

/** AI mentor conversation. */
interface ChatRepository {
    suspend fun getMessages(): List<ChatMessage>
    suspend fun sendQuestion(text: String): ChatMessage
}
