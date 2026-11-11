package com.example.asm_dong.data.remote.gamification

/** One badge returned by `gamification/me`. */
data class BadgeDto(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val icon: String = "",
    val earned: Boolean = false,
    val earnedAt: String? = null
)

/** Payload of `gamification/me`. */
data class GamificationMeDto(
    val xp: Int = 0,
    val level: Int = 1,
    val nextLevelAt: Int = 0,
    val progressPercent: Int = 0,
    val badges: List<BadgeDto> = emptyList(),
    val theme: String = "",
    val streak: Int = 0
)

/** One row of the global leaderboard. */
data class LeaderboardEntryDto(
    val rank: Int = 0,
    val name: String = "",
    val xp: Int = 0,
    val level: Int = 1,
    val avatar: String? = null
)

/** Payload of `gamification/leaderboard`. */
data class LeaderboardDto(
    val leaderboard: List<LeaderboardEntryDto> = emptyList()
)
