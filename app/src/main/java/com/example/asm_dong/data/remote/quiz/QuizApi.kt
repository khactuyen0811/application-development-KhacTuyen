package com.example.asm_dong.data.remote.quiz

import com.example.asm_dong.data.remote.ApiEnvelope
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Retrofit endpoints for practice quiz generation, retrieval and grading. */
interface QuizApi {

    @POST("quiz/generate")
    suspend fun generateQuiz(@Body request: AskGenerateRequest): ApiEnvelope<QuizDto>

    @POST("quiz/{id}/attempt")
    suspend fun submitAttempt(
        @Path("id") id: String,
        @Body request: AttemptRequest
    ): ApiEnvelope<AttemptResponse>

    @GET("quiz/{id}")
    suspend fun getQuiz(@Path("id") id: String): ApiEnvelope<QuizDto>
}
