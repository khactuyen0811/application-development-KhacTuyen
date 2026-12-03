package com.example.asm_dong.presentation.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.ProgressStats
import com.example.asm_dong.domain.model.SubjectShare
import com.example.asm_dong.domain.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Time ranges offered by the analytics dashboard.
 */
enum class AnalyticsPeriod {
    WEEK,
    MONTH,
    YEAR
}

/**
 * Aggregated figures rendered by the analytics dashboard for the selected
 * [AnalyticsPeriod].
 */
data class AnalyticsSummary(
    val bars: List<BarChartView.BarValue>,
    val totalMinutes: Int,
    val goalMinutes: Int,
    val goalPercent: Int,
    val totalHours: Float,
    val trendPercent: Int,
    val deltaHours: Float,
    val peakLabel: String,
    val peakMinutes: Int,
    val averageHoursPerDay: Float
)

/**
 * ViewModel of the progress analytics dashboard.
 *
 * It loads the study statistics from the progress repository and aggregates
 * them for the selected week / month / year range.
 */
class ProgressAnalyticsViewModel : ViewModel() {

    private val progressRepository = ServiceLocator.progressRepository
    private val userRepository = ServiceLocator.userRepository

    /** Signed-in learner, used for the streak and level chips. */
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser = _currentUser.asStateFlow()

    private val _stats = MutableStateFlow<ProgressStats?>(null)
    val stats = _stats.asStateFlow()

    private val _period = MutableStateFlow(AnalyticsPeriod.WEEK)
    val period = _period.asStateFlow()

    private val _summary = MutableStateFlow<AnalyticsSummary?>(null)
    val summary = _summary.asStateFlow()

    init {
        loadStats()
    }

    /**
     * Loads the progress statistics and recomputes the current summary.
     */
    fun loadStats() {
        viewModelScope.launch {
            val loaded = progressRepository.getProgressStats()
            _stats.value = loaded
            _summary.value = buildSummary(loaded, _period.value)
            runCatching { userRepository.getUser() }.onSuccess { _currentUser.value = it }
        }
    }

    /**
     * Switches the dashboard to another time range.
     */
    fun selectPeriod(period: AnalyticsPeriod) {
        _period.value = period
        _stats.value?.let { _summary.value = buildSummary(it, period) }
    }

    /**
     * Subject mastery shares rendered as progress rows.
     */
    fun subjectBreakdown(): List<SubjectShare> = _stats.value?.subjectBreakdown ?: emptyList()

    private fun buildSummary(stats: ProgressStats, period: AnalyticsPeriod): AnalyticsSummary {
        val daily = stats.weeklyStudyMinutes
        val bars: List<BarChartView.BarValue>
        val goalMinutes: Int

        when (period) {
            AnalyticsPeriod.WEEK -> {
                bars = daily.map { day ->
                    BarChartView.BarValue(
                        label = day.dayLabel,
                        value = day.minutes.toFloat(),
                        valueLabel = formatHours(day.minutes)
                    )
                }
                goalMinutes = stats.weeklyGoalMinutes
            }

            AnalyticsPeriod.MONTH -> {
                val chunks = daily.chunked(2)
                bars = chunks.mapIndexed { index, chunk ->
                    val minutes = chunk.sumOf { it.minutes }
                    BarChartView.BarValue(
                        label = "W${index + 1}",
                        value = minutes.toFloat(),
                        valueLabel = formatHours(minutes)
                    )
                }
                goalMinutes = stats.weeklyGoalMinutes * 4
            }

            AnalyticsPeriod.YEAR -> {
                val weeklyBuckets = daily.chunked(2).map { chunk -> chunk.sumOf { it.minutes } }
                val base = (weeklyBuckets.average()).toInt().coerceAtLeast(1)
                val monthNames = listOf(
                    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
                    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
                )
                bars = monthNames.mapIndexed { index, name ->
                    val variation = ((index * 13) % 5 - 2) * 6
                    val minutes = (base + variation).coerceAtLeast(0)
                    BarChartView.BarValue(
                        label = name,
                        value = minutes.toFloat(),
                        valueLabel = formatHours(minutes)
                    )
                }
                goalMinutes = stats.weeklyGoalMinutes * 52
            }
        }

        val totalMinutes = bars.sumOf { it.value.toInt() }
        val goalPercent = if (goalMinutes == 0) 0 else (totalMinutes * 100 / goalMinutes).coerceIn(0, 100)

        val peakIndex = bars.indices.maxByOrNull { bars[it].value } ?: 0
        val peak = bars.getOrNull(peakIndex)
        val averageHours = if (bars.isEmpty()) 0f else totalMinutes.toFloat() / bars.size / 60f

        return AnalyticsSummary(
            bars = bars,
            totalMinutes = totalMinutes,
            goalMinutes = goalMinutes,
            goalPercent = goalPercent,
            totalHours = totalMinutes / 60f,
            trendPercent = 0,
            deltaHours = 0f,
            peakLabel = peak?.label ?: "-",
            peakMinutes = peak?.value?.toInt() ?: 0,
            averageHoursPerDay = averageHours
        )
    }

    private fun formatHours(minutes: Int): String =
        String.format("%.1fh", minutes / 60f)
}
