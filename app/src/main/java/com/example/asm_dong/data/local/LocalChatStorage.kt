package com.example.asm_dong.data.local

import android.content.Context
import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.domain.model.ChatMessage
import com.google.gson.reflect.TypeToken
import java.io.File

/**
 * Local JSON file storage for AI chat messages. Persists conversation threads
 * directly to device internal storage (`chat_history.json`).
 */
object LocalChatStorage {
    private const val FILE_NAME = "chat_history.json"
    private lateinit var file: File

    fun init(context: Context) {
        file = File(context.applicationContext.filesDir, FILE_NAME)
    }

    fun saveMessages(messages: List<ChatMessage>) {
        runCatching {
            val json = ApiClient.gson.toJson(messages)
            file.writeText(json)
        }
    }

    fun loadMessages(): List<ChatMessage>? {
        return runCatching {
            if (!file.exists()) return null
            val json = file.readText()
            val type = object : TypeToken<List<ChatMessage>>() {}.type
            ApiClient.gson.fromJson<List<ChatMessage>>(json, type)
        }.getOrNull()
    }
}
