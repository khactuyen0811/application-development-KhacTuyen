package com.example.asm_dong.data.remote.chat

import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.data.remote.ApiEnvelope
import com.example.asm_dong.data.remote.ApiException
import com.example.asm_dong.data.remote.NetworkError
import com.example.asm_dong.data.remote.unwrap
import com.example.asm_dong.domain.model.ChatMessage
import com.example.asm_dong.domain.model.ChatSender
import com.example.asm_dong.domain.repository.ChatRepository
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** AI chat repository backed by the Express backend. */
class RemoteChatRepository : ChatRepository {

    private val api: ChatApi = ApiClient.create(ChatApi::class.java)

    override suspend fun getMessages(): List<ChatMessage> {
        return try {
            val page = api.history(limit = 20).unwrap()
            page.items.asReversed().flatMap { question -> question.toMessages() }
        } catch (error: ApiException) {
            throw mapError(error)
        } catch (error: HttpException) {
            throw mapError(error)
        } catch (error: IOException) {
            throw mapError(error)
        }
    }

    override suspend fun sendQuestion(text: String): ChatMessage {
        val response = try {
            api.ask(AskRequest(text)).unwrap()
        } catch (error: ApiException) {
            throw mapError(error)
        } catch (error: HttpException) {
            throw mapError(error)
        } catch (error: IOException) {
            throw mapError(error)
        }
        val question = response.question
            ?: throw Exception("The server returned an empty answer. Please try again.")
        return question.toAiMessage()
    }

    private fun QuestionDto.toMessages(): List<ChatMessage> {
        val questionId = id.orEmpty()
        val timestamp = formatTimestamp(createdAt)
        val userMessage = ChatMessage(
            id = "${questionId}_user",
            sender = ChatSender.USER,
            text = text.orEmpty(),
            timestamp = timestamp
        )
        return listOf(userMessage, toAiMessage())
    }

    private fun QuestionDto.toAiMessage(): ChatMessage {
        val answer = answer
        val explanation = answer?.simplifiedExplanation?.takeIf { it.isNotBlank() }
        val finalText = answer?.text?.takeIf { it.isNotBlank() }
        return ChatMessage(
            id = "${id.orEmpty()}_ai",
            sender = ChatSender.AI,
            text = explanation ?: finalText.orEmpty(),
            timestamp = formatTimestamp(createdAt),
            finalAnswer = answer?.text,
            steps = buildSteps(answer),
            suggestions = answer?.followUpQuestions ?: emptyList(),
            confidence = null
        )
    }

    private fun buildSteps(answer: AnswerDto?): List<String> {
        if (answer == null) return emptyList()
        val steps = answer.simplifiedExplanation
            .orEmpty()
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { it.replaceFirst(LEADING_MARKER, "").trim() }
            .filter { it.isNotEmpty() }
            .toMutableList()
        val summary = answer.keyConceptsSummary?.trim()
        if (!summary.isNullOrEmpty()) steps.add(summary)
        return steps
    }

    private fun formatTimestamp(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        for (pattern in TIMESTAMP_PATTERNS) {
            val parsed = runCatching {
                val parser = SimpleDateFormat(pattern, Locale.US)
                if (pattern.endsWith("'Z'")) {
                    parser.timeZone = TimeZone.getTimeZone("UTC")
                }
                parser.parse(raw)
            }.getOrNull()
            if (parsed != null) {
                return SimpleDateFormat("HH:mm", Locale.US).format(parsed)
            }
        }
        return raw
    }

    private fun parseErrorPayload(error: HttpException): ApiEnvelope<*>? = runCatching {
        val body = error.response()?.errorBody()?.string().orEmpty()
        ApiClient.gson.fromJson(body, ApiEnvelope::class.java)
    }.getOrNull()

    private fun mapError(error: Throwable): Exception = when (error) {
        is ApiException -> Exception(
            if (error.code == AI_NOT_CONFIGURED) AI_NOT_CONFIGURED_MESSAGE
            else NetworkError.userMessage(error)
        )
        is HttpException -> {
            val payload = parseErrorPayload(error)
            val message = if (error.code() == 503 && payload?.error?.code == AI_NOT_CONFIGURED) {
                AI_NOT_CONFIGURED_MESSAGE
            } else {
                payload?.error?.message?.takeIf { it.isNotBlank() }
                    ?: NetworkError.userMessage(error)
            }
            Exception(message)
        }
        is IOException -> Exception(NetworkError.userMessage(error))
        else -> Exception(NetworkError.userMessage(error))
    }

    private companion object {
        private const val AI_NOT_CONFIGURED = "AI_NOT_CONFIGURED"
        private const val AI_NOT_CONFIGURED_MESSAGE =
            "AI is not configured on the server. Add GEMINI_API_KEY in backend/env/gemini.env."
        private val LEADING_MARKER = Regex("^(?:\\d+[.)]|[-•*])\\s*")
        private val TIMESTAMP_PATTERNS = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS",
            "yyyy-MM-dd'T'HH:mm:ss"
        )
    }
}
