package com.example.asm_dong.data.mock

import com.example.asm_dong.data.local.ChatSession
import com.example.asm_dong.data.local.LocalChatStorage
import com.example.asm_dong.domain.model.ChatMessage
import com.example.asm_dong.domain.model.ChatSender
import com.example.asm_dong.domain.repository.ChatRepository
import kotlinx.coroutines.delay

/** Mock conversation repository with support for multiple chat history sessions. */
class MockChatRepository : ChatRepository {

    private var currentSessionId = "session_1"

    override suspend fun getMessages(): List<ChatMessage> {
        delay(200)
        val sessions = LocalChatStorage.loadSessions()
        if (sessions.isNotEmpty()) {
            val current = sessions.find { it.id == currentSessionId } ?: sessions.first()
            currentSessionId = current.id
            return current.messages
        }
        val defaultSession = ChatSession(
            id = "session_1",
            title = "Math & Science Q&A",
            updatedAt = System.currentTimeMillis(),
            messages = MockData.sampleChatMessages
        )
        LocalChatStorage.saveSessions(listOf(defaultSession))
        return defaultSession.messages
    }

    override suspend fun sendQuestion(text: String): ChatMessage {
        delay(600)
        val userMessage = ChatMessage(
            id = "user_${System.currentTimeMillis()}",
            sender = ChatSender.USER,
            text = text,
            timestamp = "Now"
        )
        val currentMessages = getMessages().toMutableList()
        currentMessages.add(userMessage)

        val reply = MockData.mockAiReply.copy(
            id = "ai_${System.currentTimeMillis()}",
            text = "Here is the step-by-step breakdown for \"$text\":\n1. Analyze the problem statement.\n2. Apply the relevant formulas or principles.\n3. Verify the final computed solution."
        )
        currentMessages.add(reply)

        val sessions = LocalChatStorage.loadSessions().toMutableList()
        val index = sessions.indexOfFirst { it.id == currentSessionId }
        val title = if (text.length > 25) text.take(25) + "..." else text
        val updated = ChatSession(
            id = currentSessionId,
            title = if (index >= 0) sessions[index].title else title,
            updatedAt = System.currentTimeMillis(),
            messages = currentMessages
        )
        if (index >= 0) {
            sessions[index] = updated
        } else {
            sessions.add(0, updated)
        }
        LocalChatStorage.saveSessions(sessions)
        return reply
    }

    fun getSessions(): List<ChatSession> {
        val sessions = LocalChatStorage.loadSessions()
        if (sessions.isEmpty()) {
            return listOf(
                ChatSession(
                    id = "session_1",
                    title = "Math & Science Q&A",
                    updatedAt = System.currentTimeMillis(),
                    messages = MockData.sampleChatMessages
                )
            )
        }
        return sessions
    }

    fun switchSession(sessionId: String) {
        currentSessionId = sessionId
    }

    fun createNewSession(title: String = "New Study Session"): ChatSession {
        val newSession = ChatSession(
            id = "session_${System.currentTimeMillis()}",
            title = title,
            updatedAt = System.currentTimeMillis(),
            messages = listOf(
                ChatMessage(
                    id = "welcome_${System.currentTimeMillis()}",
                    sender = ChatSender.AI,
                    text = "Hello! I am your AI Study Mentor. What topic would you like to discuss or practice today?",
                    timestamp = "Now"
                )
            )
        )
        currentSessionId = newSession.id
        val sessions = LocalChatStorage.loadSessions().toMutableList()
        sessions.add(0, newSession)
        LocalChatStorage.saveSessions(sessions)
        return newSession
    }
}
