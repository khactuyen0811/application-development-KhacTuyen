package com.example.asm_dong.data.mock

import com.example.asm_dong.domain.model.Badge
import com.example.asm_dong.domain.model.LeaderboardEntry
import com.example.asm_dong.domain.repository.GamificationRepository
import kotlinx.coroutines.delay

/** Mock gamification data. */
class MockGamificationRepository : GamificationRepository {

    override suspend fun getBadges(): List<Badge> {
        delay(300)
        return MockData.badges
    }

    override suspend fun getLeaderboard(): List<LeaderboardEntry> {
        delay(300)
        return MockData.leaderboard
    }
}
