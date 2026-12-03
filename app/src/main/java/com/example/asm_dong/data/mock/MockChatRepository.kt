package com.example.asm_dong.data.mock

import com.example.asm_dong.data.local.LocalChatStorage
import com.example.asm_dong.domain.model.ChatMessage
import com.example.asm_dong.domain.model.ChatSender
import com.example.asm_dong.domain.repository.ChatRepository
import kotlinx.coroutines.delay

/** Mock conversation that answers every question with a canned rich response and local JSON persistence. */
class MockChatRepository : ChatRepository {

    override suspend fun getMessages(): List<ChatMessage> {
        delay(300)
        val saved = LocalChatStorage.loadMessages()
        if (!saved.isNullOrEmpty()) {
            sharedMessages.clear()
            sharedMessages.addAll(saved)
        }
        return sharedMessages.toList()
    }

    override suspend fun sendQuestion(text: String): ChatMessage {
        delay(800)
        val userMessage = ChatMessage(
            id = "user_${System.currentTimeMillis()}",
            sender = ChatSender.USER,
            text = text,
            timestamp = "Now"
        )
        sharedMessages.add(userMessage)
        val reply = MockData.mockAiReply.copy(
            id = "ai_${System.currentTimeMillis()}",
            text = "Here is the step-by-step breakdown for \"$text\":\n1. Analyze the given problem statement.\n2. Apply the core formulas.\n3. Verify the final result."
        )
        sharedMessages.add(reply)
        LocalChatStorage.saveMessages(sharedMessages)
        return reply
    }

    companion object {
        private val sharedMessages = MockData.sampleChatMessages.toMutableList()
    }
}
