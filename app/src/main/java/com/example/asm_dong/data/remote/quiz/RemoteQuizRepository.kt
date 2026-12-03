package com.example.asm_dong.data.remote.quiz

import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.data.remote.ApiEnvelope
import com.example.asm_dong.data.remote.ApiException
import com.example.asm_dong.data.remote.NetworkError
import com.example.asm_dong.data.remote.unwrap
import com.example.asm_dong.domain.model.QuestionFeedback
import com.example.asm_dong.domain.model.QuestionType
import com.example.asm_dong.domain.model.Quiz
import com.example.asm_dong.domain.model.QuizQuestion
import com.example.asm_dong.domain.model.QuizResult
import com.example.asm_dong.domain.repository.QuizRepository
import retrofit2.HttpException
import java.io.IOException

/** Remote quiz repository backed by the Express API with an in-memory cache. */
class RemoteQuizRepository : QuizRepository {

    private val api: QuizApi by lazy { ApiClient.create(QuizApi::class.java) }

    private var cachedQuiz: Quiz? = null
    private var generatedAtMillis: Long? = null
    private var lastResult: QuizResult? = null

    override suspend fun generateQuiz(
        subjectName: String,
        difficulty: String,
        questionCount: Int,
        timerSeconds: Int
    ): Quiz = try {
        val request = AskGenerateRequest(
            basedOnSubject = subjectName,
            questionCount = questionCount.coerceIn(1, 20),
            types = listOf("multiple_choice", "short_answer", "fill_in_blank")
        )
        val dto = api.generateQuiz(request).unwrap()
        val quiz = Quiz(
            id = dto.id,
            subjectName = dto.subject ?: subjectName,
            difficulty = difficulty,
            timerSeconds = timerSeconds,
            xpReward = 25,
            questions = dto.questions.mapIndexed { index, question ->
                QuizQuestion(
                    index = index,
                    type = question.type.toQuestionType(),
                    text = question.questionText,
                    options = question.options,
                    correctIndex = -1,
                    explanation = ""
                )
            }
        )
        cachedQuiz = quiz
        generatedAtMillis = System.currentTimeMillis()
        quiz
    } catch (error: ApiException) {
        throw mapError(error)
    } catch (error: HttpException) {
        throw mapError(error)
    } catch (error: IOException) {
        throw mapError(error)
    }

    override suspend fun getCurrentQuiz(): Quiz? = cachedQuiz

    override suspend fun submitQuiz(userAnswers: Map<Int, Int>): QuizResult = try {
        val quiz = cachedQuiz
        val submittedTexts = userAnswers.mapValues { (index, optionIndex) ->
            quiz?.questions?.firstOrNull { it.index == index }?.options?.getOrNull(optionIndex)
                ?: optionIndex.toString()
        }
        val request = AttemptRequest(
            answers = userAnswers.map { (index, _) ->
                AttemptAnswer(
                    questionIndex = index,
                    userAnswer = submittedTexts[index] ?: ""
                )
            }
        )
        val activeQuiz = quiz
            ?: throw Exception("No quiz is loaded. Generate a quiz before submitting it.")
        val quizId = activeQuiz.id
        val response = api.submitAttempt(quizId, request).unwrap()
        val result = QuizResult(
            correctCount = response.score,
            totalQuestions = response.totalQuestions,
            subjectName = activeQuiz.subjectName,
            accuracyPercent = response.accuracy,
            timeSpentSeconds = elapsedSeconds(),
            xpEarned = response.xpEarned,
            currentStreakDays = response.streak,
            breakdown = response.feedback.map { feedback ->
                QuestionFeedback(
                    index = feedback.questionIndex,
                    isCorrect = feedback.isCorrect,
                    userAnswer = submittedTexts[feedback.questionIndex] ?: "",
                    correctAnswer = feedback.correctAnswer,
                    explanation = feedback.explanation ?: ""
                )
            }
        )
        lastResult = result
        result
    } catch (error: ApiException) {
        throw mapError(error)
    } catch (error: HttpException) {
        throw mapError(error)
    } catch (error: IOException) {
        throw mapError(error)
    }

    override suspend fun getLastResult(): QuizResult? = lastResult

    private fun elapsedSeconds(): Int {
        val generatedAt = generatedAtMillis ?: return 0
        return ((System.currentTimeMillis() - generatedAt) / 1000L).toInt().coerceAtLeast(0)
    }

    private fun String.toQuestionType(): QuestionType = when (lowercase()) {
        "short_answer" -> QuestionType.SHORT_ANSWER
        "fill_in_blank" -> QuestionType.FILL_IN_BLANK
        else -> QuestionType.MULTIPLE_CHOICE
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
                payload?.error?.message ?: NetworkError.userMessage(error)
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
    }
}
