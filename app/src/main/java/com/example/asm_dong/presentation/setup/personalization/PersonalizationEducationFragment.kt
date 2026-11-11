package com.example.asm_dong.presentation.setup.personalization

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentPersonalizationEducationBinding
import com.example.asm_dong.databinding.ItemEducationLevelBinding
import com.example.asm_dong.domain.model.EducationLevel
import kotlinx.coroutines.launch

/**
 * Personalization step 1: the student picks their current education level.
 * The selection is kept in the shared [PersonalizationViewModel].
 */
class PersonalizationEducationFragment : Fragment() {

    private var _binding: FragmentPersonalizationEducationBinding? = null

    private val viewModel: PersonalizationViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentPersonalizationEducationBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val binding = _binding ?: return
        binding.tvStepBadge.text = getString(R.string.setup_step_badge, STEP)
        bindProgress(STEP)
        buildLevelCards()

        binding.btnContinue.setOnClickListener {
            findNavController().navigate(R.id.action_personalizationEducation_to_subjects)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.educationLevel.collect { level ->
                    val current = _binding ?: return@collect
                    val enabled = level != null
                    current.btnContinue.isEnabled = enabled
                    current.btnContinue.backgroundTintList = ContextCompat.getColorStateList(
                        requireContext(),
                        if (enabled) R.color.brand_primary else R.color.surface_container_highest
                    )
                    current.btnContinue.setTextColor(
                        ContextCompat.getColor(
                            requireContext(),
                            if (enabled) R.color.on_primary else R.color.text_tertiary
                        )
                    )
                    renderSelection(level)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun buildLevelCards() {
        val container = _binding?.containerEducationLevels ?: return
        container.removeAllViews()

        LEVELS.forEach { option ->
            val item = ItemEducationLevelBinding.inflate(layoutInflater, container, false)
            item.tvTitle.setText(option.titleRes)
            item.tvDescription.setText(option.descRes)
            item.ivIcon.setImageResource(option.iconRes)
            item.cardLevel.setOnClickListener {
                viewModel.selectEducationLevel(option.level)
            }
            container.addView(item.root)
        }
    }

    private fun renderSelection(selected: EducationLevel?) {
        val container = _binding?.containerEducationLevels ?: return
        for (index in 0 until container.childCount) {
            val item = ItemEducationLevelBinding.bind(container.getChildAt(index))
            val level = LEVELS[index].level
            val isSelected = level == selected

            item.cardLevel.strokeColor = ContextCompat.getColor(
                requireContext(),
                if (isSelected) R.color.brand_primary else R.color.border
            )
            item.cardLevel.setCardBackgroundColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isSelected) R.color.brand_primary_soft else R.color.surface_container_lowest
                )
            )
            item.ivIcon.imageTintList = ContextCompat.getColorStateList(
                requireContext(),
                if (isSelected) R.color.brand_primary else R.color.text_secondary
            )
            item.ivCheck.setBackgroundResource(
                if (isSelected) R.drawable.bg_dot_active else R.drawable.bg_dot_inactive
            )
            item.ivCheck.backgroundTintList = ContextCompat.getColorStateList(
                requireContext(),
                if (isSelected) R.color.brand_primary else R.color.surface_container_highest
            )
            item.ivCheck.imageTintList = ContextCompat.getColorStateList(
                requireContext(),
                if (isSelected) R.color.surface_container_lowest else R.color.surface_container_highest
            )
        }
    }

    private fun bindProgress(currentStep: Int) {
        val binding = _binding ?: return
        val segments = listOf(
            binding.progressSegment1,
            binding.progressSegment2,
            binding.progressSegment3
        )
        segments.forEachIndexed { index, segment ->
            val active = index < currentStep
            segment.setBackgroundResource(
                if (active) R.drawable.bg_dot_active else R.drawable.bg_dot_inactive
            )
            segment.backgroundTintList = ContextCompat.getColorStateList(
                requireContext(),
                if (active) R.color.brand_primary else R.color.surface_container
            )
        }
    }

    private data class LevelOption(
        val level: EducationLevel,
        val titleRes: Int,
        val descRes: Int,
        val iconRes: Int
    )

    companion object {
        private const val STEP = 1

        private val LEVELS = listOf(
            LevelOption(
                EducationLevel.MIDDLE_SCHOOL,
                R.string.setup_edu_middle_school,
                R.string.setup_edu_middle_school_desc,
                R.drawable.ic_setup_menu_book
            ),
            LevelOption(
                EducationLevel.HIGH_SCHOOL,
                R.string.setup_edu_high_school,
                R.string.setup_edu_high_school_desc,
                R.drawable.ic_setup_explore
            ),
            LevelOption(
                EducationLevel.UNIVERSITY,
                R.string.setup_edu_university,
                R.string.setup_edu_university_desc,
                R.drawable.ic_setup_workspace_premium
            )
        )
    }
}
