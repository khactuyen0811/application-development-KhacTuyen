package com.example.asm_dong.data.remote.gamification

import com.example.asm_dong.data.remote.ApiEnvelope
import retrofit2.http.GET

/** Gamification endpoints of the backend. */
interface GamificationApi {

    @GET("gamification/me")
    suspend fun getMe(): ApiEnvelope<GamificationMeDto>

    @GET("gamification/leaderboard")
    suspend fun getLeaderboard(): ApiEnvelope<LeaderboardDto>
}
