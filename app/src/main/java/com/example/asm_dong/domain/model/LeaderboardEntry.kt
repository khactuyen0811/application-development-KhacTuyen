package com.example.asm_dong.domain.model

data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val xp: Int,
    val level: Int,
    val iconName: String? = null,
    val isCurrentUser: Boolean = false
)
