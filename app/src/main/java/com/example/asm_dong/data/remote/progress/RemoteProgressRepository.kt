package com.example.asm_dong.data.remote.progress

import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.data.remote.ApiException
import com.example.asm_dong.data.remote.NetworkError
import com.example.asm_dong.data.remote.unwrap
import com.example.asm_dong.domain.model.DailyStudy
import com.example.asm_dong.domain.model.DashboardStats
import com.example.asm_dong.domain.model.ProgressStats
import com.example.asm_dong.domain.model.SubjectShare
import com.example.asm_dong.domain.repository.ProgressRepository
import retrofit2.HttpException
import java.io.IOException
import kotlin.math.roundToInt

/** Backend backed learning statistics for the home dashboard and analytics. */
class RemoteProgressRepository : ProgressRepository {

    private val api: ProgressApi = ApiClient.create(ProgressApi::class.java)

    override suspend fun getDashboardStats(): DashboardStats = try {
        val dashboard = api.getDashboard().unwrap()
        val bookmarks = try {
            api.bookmarkCount().unwrap().pagination?.total ?: 0
        } catch (error: HttpException) {
            0
        } catch (error: IOException) {
            0
        } catch (error: ApiException) {
            0
        }
        DashboardStats(
            questionsAsked = dashboard.totalQuestions,
            quizAccuracyPercent = dashboard.quizAccuracy.roundToInt(),
            minutesToday = dashboard.timeSpentMinutes,
            bookmarks = bookmarks
        )
    } catch (error: HttpException) {
        throw Exception(NetworkError.userMessage(error))
    } catch (error: IOException) {
        throw Exception(NetworkError.userMessage(error))
    } catch (error: ApiException) {
        throw Exception(NetworkError.userMessage(error))
    }

    /**
     * Builds the analytics view model from the dashboard payload. The weekly
     * per-day split is a demo fallback derived from the total study minutes
     * because the backend has no per-day data.
     */
    override suspend fun getProgressStats(): ProgressStats = try {
        val dashboard = api.getDashboard().unwrap()
        val totalMinutes = dashboard.timeSpentMinutes
        val weekly = weeklyStudyMinutes(totalMinutes)
        val questionTotal = dashboard.subjectBreakdown.values.sum()
        val subjects = dashboard.subjectBreakdown.map { (name, count) ->
            SubjectShare(
                subjectName = name,
                percent = if (questionTotal == 0) 0 else count * 100 / questionTotal
            )
        }
        val goalMinutes = WEEKLY_GOAL_MINUTES
        ProgressStats(
            weeklyStudyMinutes = weekly,
            totalStudyMinutes = totalMinutes,
            weeklyGoalMinutes = goalMinutes,
            goalPercent = (totalMinutes * 100 / goalMinutes).coerceAtMost(100),
            subjectBreakdown = subjects,
            quizAccuracyPercent = dashboard.quizAccuracy.roundToInt()
        )
    } catch (error: HttpException) {
        throw Exception(NetworkError.userMessage(error))
    } catch (error: IOException) {
        throw Exception(NetworkError.userMessage(error))
    } catch (error: ApiException) {
        throw Exception(NetworkError.userMessage(error))
    }

    private fun weeklyStudyMinutes(totalMinutes: Int): List<DailyStudy> {
        val weights = listOf(1.0, 1.5, 1.0, 2.0, 1.5, 1.5, 1.0)
        val weightSum = weights.sum()
        val minutes = weights.map { (totalMinutes * it / weightSum).roundToInt() }.toMutableList()
        if (minutes.isNotEmpty()) {
            val remainder = totalMinutes - minutes.sum()
            val lastIndex = minutes.lastIndex
            minutes[lastIndex] = (minutes[lastIndex] + remainder).coerceAtLeast(0)
        }
        return DAY_LABELS.mapIndexed { index, label -> DailyStudy(label, minutes[index]) }
    }

    private companion object {
        const val WEEKLY_GOAL_MINUTES = 300
        val DAY_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }
}
