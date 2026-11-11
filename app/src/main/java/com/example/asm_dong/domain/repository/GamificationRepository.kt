package com.example.asm_dong.domain.repository

import com.example.asm_dong.domain.model.Badge
import com.example.asm_dong.domain.model.LeaderboardEntry

/** XP, badges and leaderboard data. */
interface GamificationRepository {
    suspend fun getBadges(): List<Badge>
    suspend fun getLeaderboard(): List<LeaderboardEntry>
}
