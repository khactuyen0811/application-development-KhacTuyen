package com.example.asm_dong.domain.model

enum class BadgeCategory(val label: String) {
    ACHIEVEMENT("Achievement"),
    STREAK("Streak"),
    SUBJECT("Subject"),
    SPEED("Speed")
}

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val category: BadgeCategory,
    val unlocked: Boolean,
    val progress: Int,
    val target: Int
)
