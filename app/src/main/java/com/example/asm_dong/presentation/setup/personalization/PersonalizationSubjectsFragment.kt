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
import com.example.asm_dong.databinding.FragmentPersonalizationSubjectsBinding
import com.example.asm_dong.domain.model.Subject
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

/**
 * Personalization step 2: the student multi-selects the subjects they want help
 * with. At least one subject must be selected to continue.
 */
class PersonalizationSubjectsFragment : Fragment() {

    private var _binding: FragmentPersonalizationSubjectsBinding? = null

    private val viewModel: PersonalizationViewModel by activityViewModels()

    private val chipsBySubject = mutableMapOf<String, Chip>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentPersonalizationSubjectsBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val binding = _binding ?: return
        binding.tvStepBadge.text = getString(R.string.setup_step_badge, STEP)
        bindProgress(STEP)
        buildChips()

        binding.btnContinue.setOnClickListener {
            findNavController().navigate(R.id.action_personalizationSubjects_to_style)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.selectedSubjects.collect { selected ->
                    val current = _binding ?: return@collect
                    val enabled = selected.isNotEmpty()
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
                    current.tvSelectedCount.text = getString(
                        R.string.setup_subjects_selected_count,
                        selected.size
                    )
                    renderChips(selected)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        chipsBySubject.clear()
        _binding = null
    }

    private fun buildChips() {
        val group = _binding?.chipGroupSubjects ?: return
        group.removeAllViews()
        chipsBySubject.clear()

        viewModel.availableSubjects.forEach { subject ->
            val chip = Chip(requireContext()).apply {
                text = subject.name
                isCheckable = true
                setCheckedIconVisible(false)
                isClickable = true
                tag = subject.id
                setTextAppearance(R.style.TextAppearance_ASMDong_LabelMd)
                setChipIconResource(iconFor(subject))
                setChipIconVisible(true)
                setOnClickListener {
                    viewModel.toggleSubject(subject)
                }
            }
            applyChipStyle(chip, selected = false)
            chipsBySubject[subject.id] = chip
            group.addView(chip)
        }
    }

    /**
     * Applies the shared [Widget.ASMDong.Chip] / [Widget.ASMDong.Chip.Selected]
     * design-system styles to a chip instance. Values are read from the style
     * resource so the design system stays the single source of truth, with the
     * matching design tokens as fallback.
     */
    private fun applyChipStyle(chip: Chip, selected: Boolean) {
        val styleRes = if (selected) {
            R.style.Widget_ASMDong_Chip_Selected
        } else {
            R.style.Widget_ASMDong_Chip
        }
        val attrIds = intArrayOf(
            com.google.android.material.R.attr.chipBackgroundColor,
            com.google.android.material.R.attr.chipStrokeColor,
            com.google.android.material.R.attr.chipStrokeWidth,
            com.google.android.material.R.attr.chipCornerRadius,
            com.google.android.material.R.attr.chipMinHeight,
            com.google.android.material.R.attr.chipIconTint,
            android.R.attr.textColor
        )
        val attrs = requireContext().obtainStyledAttributes(styleRes, attrIds)

        val background = attrs.getColorStateList(0)
            ?: ContextCompat.getColorStateList(
                requireContext(),
                if (selected) R.color.brand_primary_soft else R.color.surface_container_lowest
            )
        val stroke = attrs.getColorStateList(1)
            ?: ContextCompat.getColorStateList(
                requireContext(),
                if (selected) R.color.brand_primary else R.color.border
            )
        val text = attrs.getColorStateList(6)
            ?: ContextCompat.getColorStateList(
                requireContext(),
                if (selected) R.color.brand_primary else R.color.text_secondary
            )

        chip.setChipBackgroundColor(background)
        chip.setChipStrokeColor(stroke)
        chip.setTextColor(text)

        attrs.getDimension(2, 0f).takeIf { it > 0f }?.let { chip.setChipStrokeWidth(it) }
        attrs.getDimension(3, 0f).takeIf { it > 0f }?.let { chip.setChipCornerRadius(it) }
        attrs.getDimension(4, 0f).takeIf { it > 0f }?.let { chip.setChipMinHeight(it) }
        attrs.recycle()

        chip.setChipIconTint(
            ContextCompat.getColorStateList(
                requireContext(),
                if (selected) R.color.brand_primary else R.color.text_secondary
            )
        )
    }

    private fun renderChips(selected: List<Subject>) {
        val selectedIds = selected.map { it.id }.toSet()
        chipsBySubject.forEach { (id, chip) ->
            val isSelected = selectedIds.contains(id)
            chip.isChecked = isSelected
            chip.setChipIconVisible(true)
            chip.setChipIconResource(
                if (isSelected) R.drawable.ic_setup_check else iconFor(subjectById(id))
            )
            applyChipStyle(chip, isSelected)
        }
    }

    private fun subjectById(id: String): Subject =
        viewModel.availableSubjects.firstOrNull { it.id == id }
            ?: Subject(id, id, "", 0)

    private fun iconFor(subject: Subject): Int = when (subject.iconName) {
        "calculate" -> R.drawable.ic_setup_calculate
        "science" -> R.drawable.ic_setup_science
        "experiment" -> R.drawable.ic_setup_experiment
        "translate" -> R.drawable.ic_setup_translate
        "auto_stories" -> R.drawable.ic_setup_auto_stories
        "history_edu" -> R.drawable.ic_setup_history_edu
        else -> R.drawable.ic_setup_grid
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

    companion object {
        private const val STEP = 2
    }
}
