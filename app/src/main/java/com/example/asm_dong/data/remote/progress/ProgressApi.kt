package com.example.asm_dong.data.remote.progress

import com.example.asm_dong.data.remote.ApiEnvelope
import retrofit2.http.GET
import retrofit2.http.Query

/** Progress and bookmark endpoints of the backend. */
interface ProgressApi {

    @GET("progress/dashboard")
    suspend fun getDashboard(): ApiEnvelope<DashboardDto>

    @GET("progress/insights")
    suspend fun getInsights(): ApiEnvelope<InsightsDto>

    @GET("bookmarks")
    suspend fun bookmarkCount(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 1
    ): ApiEnvelope<BookmarkCountDto>
}
