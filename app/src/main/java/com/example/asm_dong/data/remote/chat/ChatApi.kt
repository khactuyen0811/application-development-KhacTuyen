package com.example.asm_dong.data.remote.chat

import com.example.asm_dong.data.remote.ApiEnvelope
import com.example.asm_dong.data.remote.PagedData
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/** Retrofit endpoints for the AI chat feature. */
interface ChatApi {

    @GET("questions")
    suspend fun history(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): ApiEnvelope<PagedData<QuestionDto>>

    @POST("questions")
    suspend fun ask(@Body request: AskRequest): ApiEnvelope<AskResponse>
}
