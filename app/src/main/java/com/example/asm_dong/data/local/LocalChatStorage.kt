package com.example.asm_dong.data.local

import android.content.Context
import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.domain.model.ChatMessage
import com.google.gson.reflect.TypeToken
import java.io.File

/**
 * Chat session data representing a separate chat thread history.
 */
data class ChatSession(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messages: List<ChatMessage>
)

/**
 * Local JSON file storage for AI chat sessions and message history.
 */
object LocalChatStorage {
    private const val FILE_NAME = "chat_sessions.json"
    private lateinit var file: File

    fun init(context: Context) {
        file = File(context.applicationContext.filesDir, FILE_NAME)
    }

    fun saveSessions(sessions: List<ChatSession>) {
        runCatching {
            val json = ApiClient.gson.toJson(sessions)
            file.writeText(json)
        }
    }

    fun loadSessions(): List<ChatSession> {
        return runCatching {
            if (!file.exists()) return emptyList()
            val json = file.readText()
            val type = object : TypeToken<List<ChatSession>>() {}.type
            ApiClient.gson.fromJson<List<ChatSession>>(json, type) ?: emptyList()
        }.getOrNull() ?: emptyList()
    }

    @Deprecated("Legacy method")
    fun saveMessages(messages: List<ChatMessage>) {
        // no-op for backward compatibility
    }

    @Deprecated("Legacy method")
    fun loadMessages(): List<ChatMessage>? {
        return null
    }
}
