package com.example.asm_dong.presentation.progress

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentProgressAnalyticsBinding
import com.example.asm_dong.domain.model.SubjectShare
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch

/**
 * Dashboard presenting the learner's study analytics: study time chart with a
 * goal gauge, quiz accuracy, subject mastery breakdown and an AI recommendation.
 */
class ProgressAnalyticsFragment : Fragment() {

    private var _binding: FragmentProgressAnalyticsBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val viewModel: ProgressAnalyticsViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProgressAnalyticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupPeriodSelector()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.period.collect { renderPeriod(it) }
                }
                launch {
                    viewModel.summary.collect { summary -> summary?.let { renderSummary(it) } }
                }
                launch {
                    viewModel.stats.collect { stats ->
                        stats?.let {
                            binding.txtQuizAccuracy.text = getString(
                                R.string.practice_progress_percent,
                                it.quizAccuracyPercent
                            )
                            binding.progressQuizAccuracy.progress = it.quizAccuracyPercent
                            renderSubjects(viewModel.subjectBreakdown())
                        }
                    }
                }
                launch {
                    viewModel.currentUser.collect { user ->
                        if (user != null) {
                            binding.chipStreak.text = getString(
                                R.string.practice_progress_streak,
                                user.streakDays
                            )
                        }
                    }
                }
            }
        }
    }

    private fun setupPeriodSelector() {
        binding.segWeek.setOnClickListener { viewModel.selectPeriod(AnalyticsPeriod.WEEK) }
        binding.segMonth.setOnClickListener { viewModel.selectPeriod(AnalyticsPeriod.MONTH) }
        binding.segYear.setOnClickListener { viewModel.selectPeriod(AnalyticsPeriod.YEAR) }

        renderPeriod(AnalyticsPeriod.WEEK)
    }

    private fun renderPeriod(period: AnalyticsPeriod) {
        styleSegment(binding.segWeek, period == AnalyticsPeriod.WEEK)
        styleSegment(binding.segMonth, period == AnalyticsPeriod.MONTH)
        styleSegment(binding.segYear, period == AnalyticsPeriod.YEAR)

        binding.txtStudyTitle.setText(
            when (period) {
                AnalyticsPeriod.WEEK -> R.string.practice_progress_weekly_title
                AnalyticsPeriod.MONTH -> R.string.practice_progress_period_month
                AnalyticsPeriod.YEAR -> R.string.practice_progress_period_year
            }
        )
    }

    private fun styleSegment(segment: TextView, isSelected: Boolean) {
        segment.setBackgroundResource(
            if (isSelected) R.drawable.bg_soft_primary else R.drawable.bg_input
        )
        segment.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (isSelected) R.color.brand_primary else R.color.text_secondary
            )
        )
    }

    private fun renderSummary(summary: AnalyticsSummary) {
        binding.txtStudyHours.text = getString(R.string.practice_progress_hours, summary.totalHours)
        binding.txtStudyTrend.text = getString(R.string.practice_progress_trend, summary.trendPercent)
        binding.txtStudyDelta.text = getString(R.string.practice_progress_vs_last, summary.deltaHours)

        binding.gaugeGoal.setPercent(summary.goalPercent)
        binding.gaugeGoal.setCaption(
            getString(R.string.practice_progress_goal_of, summary.goalMinutes / 60)
        )

        binding.barChart.setValues(summary.bars)

        binding.txtPeakDay.text = getString(
            R.string.practice_progress_peak_day,
            summary.peakLabel,
            summary.peakMinutes
        )
        binding.txtAvgPerDay.text = getString(
            R.string.practice_progress_avg_per_day,
            summary.averageHoursPerDay
        )
    }

    private fun renderSubjects(shares: List<SubjectShare>) {
        binding.subjectContainer.removeAllViews()
        shares.forEachIndexed { index, share ->
            binding.subjectContainer.addView(buildSubjectCard(share, index))
        }
    }

    private fun buildSubjectCard(share: SubjectShare, index: Int): View {
        val context: Context = requireContext()

        val card = MaterialCardView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).also { lp ->
                if (index > 0) lp.topMargin = resources.getDimensionPixelSize(R.dimen.space_sm)
            }
            radius = resources.getDimension(R.dimen.radius_lg)
            cardElevation = 0f
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.surface_container_lowest))
            strokeWidth = resources.getDimensionPixelSize(R.dimen.stroke_width)
            strokeColor = ContextCompat.getColor(context, R.color.border)
            setContentPadding(
                resources.getDimensionPixelSize(R.dimen.space_md),
                resources.getDimensionPixelSize(R.dimen.space_md),
                resources.getDimensionPixelSize(R.dimen.space_md),
                resources.getDimensionPixelSize(R.dimen.space_md)
            )
        }

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        val name = TextView(context).apply {
            text = share.subjectName
            setTextAppearance(R.style.TextAppearance_ASMDong_HeadlineSm)
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }

        val percent = TextView(context).apply {
            text = getString(R.string.practice_progress_percent, share.percent)
            setTextAppearance(R.style.TextAppearance_ASMDong_HeadlineSm)
            setTextColor(ContextCompat.getColor(context, R.color.brand_primary))
        }

        header.addView(name)
        header.addView(percent)

        val progress = LinearProgressIndicator(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).also { lp ->
                lp.topMargin = resources.getDimensionPixelSize(R.dimen.space_sm)
            }
            max = 100
            progress = share.percent
            trackThickness = resources.getDimensionPixelSize(R.dimen.progress_track_thick)
            trackColor = ContextCompat.getColor(context, R.color.surface_container_high)
            setIndicatorColor(ContextCompat.getColor(context, R.color.brand_primary))
        }

        val caption = TextView(context).apply {
            text = getString(R.string.practice_progress_mastery)
            setTextAppearance(R.style.TextAppearance_ASMDong_LabelSm)
            setTextColor(ContextCompat.getColor(context, R.color.text_tertiary))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).also { lp ->
                lp.topMargin = resources.getDimensionPixelSize(R.dimen.space_xs)
            }
        }

        content.addView(header)
        content.addView(progress)
        content.addView(caption)
        card.addView(content)

        return card
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
