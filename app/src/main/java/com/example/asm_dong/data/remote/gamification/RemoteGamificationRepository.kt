package com.example.asm_dong.data.remote.gamification

import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.data.remote.ApiException
import com.example.asm_dong.data.remote.NetworkError
import com.example.asm_dong.data.remote.TokenStore
import com.example.asm_dong.data.remote.unwrap
import com.example.asm_dong.domain.model.Badge
import com.example.asm_dong.domain.model.BadgeCategory
import com.example.asm_dong.domain.model.LeaderboardEntry
import com.example.asm_dong.domain.repository.GamificationRepository
import retrofit2.HttpException
import java.io.IOException

/** Backend backed XP, badges and leaderboard data. */
class RemoteGamificationRepository : GamificationRepository {

    private val api: GamificationApi = ApiClient.create(GamificationApi::class.java)

    override suspend fun getBadges(): List<Badge> = try {
        api.getMe().unwrap().badges.map { badge -> badge.toDomain() }
    } catch (error: HttpException) {
        throw Exception(NetworkError.userMessage(error))
    } catch (error: IOException) {
        throw Exception(NetworkError.userMessage(error))
    } catch (error: ApiException) {
        throw Exception(NetworkError.userMessage(error))
    }

    override suspend fun getLeaderboard(): List<LeaderboardEntry> = try {
        val currentName = TokenStore.userName()
        val currentEmail = TokenStore.userEmail()
        api.getLeaderboard().unwrap().leaderboard.map { entry ->
            LeaderboardEntry(
                rank = entry.rank,
                name = entry.name,
                xp = entry.xp,
                level = entry.level,
                iconName = entry.avatar,
                isCurrentUser = entry.name == currentName || entry.name == currentEmail
            )
        }
    } catch (error: HttpException) {
        throw Exception(NetworkError.userMessage(error))
    } catch (error: IOException) {
        throw Exception(NetworkError.userMessage(error))
    } catch (error: ApiException) {
        throw Exception(NetworkError.userMessage(error))
    }

    private fun BadgeDto.toDomain(): Badge = Badge(
        id = id,
        title = name,
        description = description,
        iconName = icon,
        category = categoryFor(id),
        unlocked = earned,
        progress = if (earned) 1 else 0,
        target = 1
    )

    private fun categoryFor(id: String): BadgeCategory = when {
        id.contains("streak", ignoreCase = true) -> BadgeCategory.STREAK
        id.contains("level", ignoreCase = true) -> BadgeCategory.SUBJECT
        else -> BadgeCategory.ACHIEVEMENT
    }
}
