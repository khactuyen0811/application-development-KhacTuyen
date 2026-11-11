package com.example.asm_dong.data.mock

import com.example.asm_dong.domain.model.ChatMessage
import com.example.asm_dong.domain.model.ChatSender
import com.example.asm_dong.domain.repository.ChatRepository
import kotlinx.coroutines.delay

/** Mock conversation that answers every question with a canned rich response. */
class MockChatRepository : ChatRepository {

    private val messages: MutableList<ChatMessage> = MockData.sampleChatMessages.toMutableList()

    override suspend fun getMessages(): List<ChatMessage> {
        delay(400)
        return messages.toList()
    }

    override suspend fun sendQuestion(text: String): ChatMessage {
        delay(1200)
        val userMessage = ChatMessage(
            id = "user_${messages.size}",
            sender = ChatSender.USER,
            text = text,
            timestamp = ""
        )
        messages.add(userMessage)
        val reply = MockData.mockAiReply.copy(id = "ai_${messages.size}")
        messages.add(reply)
        return reply
    }
}
