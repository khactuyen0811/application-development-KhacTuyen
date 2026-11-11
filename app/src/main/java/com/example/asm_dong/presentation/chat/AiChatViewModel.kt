package com.example.asm_dong.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.ChatMessage
import com.example.asm_dong.domain.model.ChatSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Drives the AI mentor conversation: holds the thread, tracks the pending state
 * while the mentor is thinking and appends the answer once it arrives.
 */
class AiChatViewModel : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        loadMessages()
    }

    /** Loads the existing conversation thread. */
    fun loadMessages() {
        viewModelScope.launch {
            runCatching { ServiceLocator.chatRepository.getMessages() }
                .onSuccess { list -> _messages.value = list }
                .onFailure { _error.value = it.message }
        }
    }

    /**
     * Sends [text] to the mentor. The user bubble appears immediately, then the
     * AI answer is appended when the repository resolves it.
     */
    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isThinking.value) return

        val userMessage = ChatMessage(
            id = "local_user_${System.currentTimeMillis()}",
            sender = ChatSender.USER,
            text = trimmed,
            timestamp = nowLabel()
        )
        _messages.value = _messages.value + userMessage
        _isThinking.value = true
        _error.value = null

        viewModelScope.launch {
            runCatching { ServiceLocator.chatRepository.sendQuestion(trimmed) }
                .onSuccess { reply -> _messages.value = _messages.value + reply }
                .onFailure { _error.value = it.message }
            _isThinking.value = false
        }
    }

    /** Clears the pending error message. */
    fun clearError() {
        _error.value = null
    }

    private fun nowLabel(): String {
        val calendar = java.util.Calendar.getInstance()
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val minute = calendar.get(java.util.Calendar.MINUTE)
        return String.format("%02d:%02d", hour, minute)
    }
}
