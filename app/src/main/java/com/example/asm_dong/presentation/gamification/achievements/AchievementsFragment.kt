package com.example.asm_dong.presentation.gamification.achievements

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentAchievementsBinding
import com.example.asm_dong.domain.model.BadgeCategory
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

/**
 * Achievements screen: level/XP hero banner, category filters and the badge grid.
 */
class AchievementsFragment : Fragment() {

    private var _binding: FragmentAchievementsBinding? = null
    private val binding: FragmentAchievementsBinding get() = requireNotNull(_binding)

    private val viewModel: AchievementsViewModel by viewModels { AchievementsViewModel.Factory }

    private val badgeAdapter = BadgeAdapter()
    private val chipMap = mutableMapOf<BadgeCategory?, Chip>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAchievementsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backButton.setOnClickListener { findNavController().navigateUp() }

        binding.badgeGrid.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.badgeGrid.adapter = badgeAdapter

        buildFilterChips()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isLoading.collect { loading ->
                        binding.loadingIndicator.isVisible = loading
                    }
                }
                launch {
                    viewModel.errorMessage.collect { message ->
                        if (message != null) {
                            binding.unlockedCount.text = message
                        }
                    }
                }
                launch {
                    viewModel.content.collect { data -> render(data) }
                }
            }
        }
    }

    private fun buildFilterChips() {
        val context = requireContext()
        val categories = listOf<BadgeCategory?>(null) + BadgeCategory.entries.toList()
        categories.forEach { category ->
            val chip = Chip(context).apply {
                id = View.generateViewId()
                text = labelFor(category)
                isClickable = true
                chipMinHeight = resources.getDimension(R.dimen.chip_height)
                chipCornerRadius = resources.getDimension(R.dimen.radius_full)
                setEnsureMinTouchTargetSize(false)
                setTextAppearance(R.style.TextAppearance_ASMDong_LabelMd)
                chipIcon = ContextCompat.getDrawable(context, iconFor(category))
                isChipIconVisible = true
                chipIconSize = resources.getDimension(R.dimen.icon_size_sm)
                chipIconTint = ContextCompat.getColorStateList(context, R.color.text_secondary)
                setOnClickListener { viewModel.selectCategory(category) }
            }
            chipMap[category] = chip
            binding.filterGroup.addView(chip)
        }
        applyChipSelection(null)
    }

    private fun iconFor(category: BadgeCategory?): Int = when (category) {
        null -> R.drawable.ic_gami_star
        BadgeCategory.ACHIEVEMENT -> R.drawable.ic_gami_award
        BadgeCategory.STREAK -> R.drawable.ic_gami_fire
        BadgeCategory.SUBJECT -> R.drawable.ic_gami_book
        BadgeCategory.SPEED -> R.drawable.ic_gami_bolt
    }

    private fun labelFor(category: BadgeCategory?): String = when (category) {
        null -> getString(R.string.gami_achievements_filter_all)
        BadgeCategory.ACHIEVEMENT -> getString(R.string.gami_achievements_filter_achievement)
        BadgeCategory.STREAK -> getString(R.string.gami_achievements_filter_streak)
        BadgeCategory.SUBJECT -> getString(R.string.gami_achievements_filter_subject)
        BadgeCategory.SPEED -> getString(R.string.gami_achievements_filter_speed)
    }

    private fun applyChipSelection(selected: BadgeCategory?) {
        chipMap.forEach { (category, chip) ->
            val isSelected = category == selected
            chip.chipBackgroundColor = ContextCompat.getColorStateList(
                requireContext(),
                if (isSelected) R.color.brand_primary else R.color.surface_container_lowest
            )
            chip.chipStrokeWidth = resources.getDimension(R.dimen.stroke_width)
            chip.chipStrokeColor = ContextCompat.getColorStateList(
                requireContext(),
                if (isSelected) R.color.brand_primary else R.color.border
            )
            chip.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isSelected) R.color.on_primary else R.color.text_secondary
                )
            )
            chip.chipIconTint = ContextCompat.getColorStateList(
                requireContext(),
                if (isSelected) R.color.on_primary else R.color.text_secondary
            )
        }
    }

    private fun render(data: AchievementsUiState) {
        badgeAdapter.submitList(data.badges)
        binding.unlockedCount.text = getString(
            R.string.gami_achievements_unlocked_count,
            data.unlockedCount,
            data.totalCount
        )
        binding.rankHint.text = getString(R.string.gami_achievements_rank_hint, 15)
        binding.rewardValue.text =
            getString(R.string.gami_achievements_reward_value, data.rewardXp)
        binding.xpProgressText.text = getString(
            R.string.gami_achievements_xp_progress,
            data.xp,
            data.xpToNextLevel
        )
        binding.xpToNextText.text = getString(
            R.string.gami_achievements_xp_to_next,
            (data.xpToNextLevel - data.xp).coerceAtLeast(0),
            data.level + 1
        )
        val percent = if (data.xpToNextLevel > 0) {
            (data.xp * 100 / data.xpToNextLevel).coerceIn(0, 100)
        } else {
            0
        }
        binding.xpProgress.setProgressCompat(percent, true)
        applyChipSelection(viewModel.selectedCategory.value)
    }

    override fun onDestroyView() {
        binding.badgeGrid.adapter = null
        chipMap.clear()
        _binding = null
        super.onDestroyView()
    }
}
