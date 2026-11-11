package com.example.asm_dong.data.remote.auth

import com.example.asm_dong.domain.model.EducationLevel
import com.example.asm_dong.domain.model.ExplanationStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class UserMapperTest {

    private fun dto(
        educationLevel: String? = "high_school",
        explanationStyle: String? = "detailed",
        xp: Int = 0,
        level: Int = 1,
        streak: Int = 0,
        avatar: String? = null
    ) = UserDto(
        id = "u1",
        email = "ada@example.com",
        name = "Ada",
        avatar = avatar,
        educationLevel = educationLevel,
        subjects = listOf("Math", "Physics"),
        explanationStyle = explanationStyle,
        xp = xp,
        level = level,
        streak = streak
    )

    @Test
    fun maps_educationLevel_values() {
        assertEquals(EducationLevel.MIDDLE_SCHOOL, dto(educationLevel = "middle_school").toDomain().educationLevel)
        assertEquals(EducationLevel.HIGH_SCHOOL, dto(educationLevel = "high_school").toDomain().educationLevel)
        assertEquals(EducationLevel.UNIVERSITY, dto(educationLevel = "university").toDomain().educationLevel)
    }

    @Test
    fun maps_explanationStyle_values() {
        assertEquals(ExplanationStyle.SHORT, dto(explanationStyle = "short").toDomain().explanationStyle)
        assertEquals(ExplanationStyle.DETAILED, dto(explanationStyle = "detailed").toDomain().explanationStyle)
        assertEquals(ExplanationStyle.CONCEPTUAL, dto(explanationStyle = "step_by_step").toDomain().explanationStyle)
    }

    @Test
    fun unknownEnumValues_fallBackSafely() {
        val user = dto(educationLevel = "primary_school", explanationStyle = "poetic").toDomain()
        assertEquals(EducationLevel.HIGH_SCHOOL, user.educationLevel)
        assertEquals(ExplanationStyle.DETAILED, user.explanationStyle)

        val nullUser = dto(educationLevel = null, explanationStyle = null).toDomain()
        assertEquals(EducationLevel.HIGH_SCHOOL, nullUser.educationLevel)
        assertEquals(ExplanationStyle.DETAILED, nullUser.explanationStyle)
    }

    @Test
    fun maps_xpToNextLevel_asNextThreshold() {
        assertEquals(100, dto(xp = 0, level = 1).toDomain().xpToNextLevel)
        assertEquals(250, dto(xp = 100, level = 2).toDomain().xpToNextLevel)
        assertEquals(500, dto(xp = 310, level = 3).toDomain().xpToNextLevel)
        assertEquals(900, dto(xp = 500, level = 4).toDomain().xpToNextLevel)
    }

    @Test
    fun maps_xpToNextLevel_beyondThresholds_usesLevelFallback() {
        assertEquals(1200, dto(xp = 5000, level = 12).toDomain().xpToNextLevel)
    }

    @Test
    fun maps_streakAvatarAndIdentity() {
        val user = dto(streak = 6, avatar = "https://cdn.example.com/a.png").toDomain()

        assertEquals("u1", user.id)
        assertEquals("Ada", user.name)
        assertEquals("ada@example.com", user.email)
        assertEquals(listOf("Math", "Physics"), user.subjects)
        assertEquals(6, user.streakDays)
        assertEquals("https://cdn.example.com/a.png", user.avatarUrl)
        assertEquals(null, dto(avatar = null).toDomain().avatarUrl)
    }
}
