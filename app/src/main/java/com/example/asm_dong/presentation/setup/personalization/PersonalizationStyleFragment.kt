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
import com.example.asm_dong.databinding.FragmentPersonalizationStyleBinding
import com.example.asm_dong.databinding.ItemStyleOptionBinding
import com.example.asm_dong.domain.model.ExplanationStyle
import kotlinx.coroutines.launch

/**
 * Personalization step 3: the student picks how the AI mentor should explain
 * answers and can review a summary of the choices made in the previous steps.
 */
class PersonalizationStyleFragment : Fragment() {

    private var _binding: FragmentPersonalizationStyleBinding? = null

    private val viewModel: PersonalizationViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentPersonalizationStyleBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val binding = _binding ?: return
        binding.tvStepBadge.text = getString(R.string.setup_step_badge, STEP)
        bindProgress(STEP)
        buildStyleOptions()

        binding.btnContinue.setOnClickListener {
            viewModel.savePersonalization {
                if (isAdded) {
                    findNavController().navigate(R.id.action_personalizationStyle_to_home)
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.explanationStyle.collect { style ->
                        val current = _binding ?: return@collect
                        val enabled = style != null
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
                        renderSelection(style)
                    }
                }
                launch {
                    viewModel.educationLevel.collect { level ->
                        val current = _binding ?: return@collect
                        current.tvSummaryLevel.text = level?.label
                            ?: getString(R.string.setup_style_summary_none)
                    }
                }
                launch {
                    viewModel.selectedSubjects.collect { subjects ->
                        val current = _binding ?: return@collect
                        current.tvSummarySubjects.text = if (subjects.isEmpty()) {
                            getString(R.string.setup_style_summary_none)
                        } else {
                            subjects.joinToString(", ") { it.name }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun buildStyleOptions() {
        val container = _binding?.containerStyleOptions ?: return
        container.removeAllViews()

        ExplanationStyle.entries.forEach { style ->
            val item = ItemStyleOptionBinding.inflate(layoutInflater, container, false)
            item.tvTitle.text = style.label
            item.tvDescription.text = style.description
            item.tvBadge.visibility = if (style == ExplanationStyle.DETAILED) View.VISIBLE else View.GONE
            item.cardStyle.setOnClickListener {
                viewModel.selectExplanationStyle(style)
            }
            container.addView(item.root)
        }
    }

    private fun renderSelection(selected: ExplanationStyle?) {
        val container = _binding?.containerStyleOptions ?: return
        for (index in 0 until container.childCount) {
            val item = ItemStyleOptionBinding.bind(container.getChildAt(index))
            val style = ExplanationStyle.entries[index]
            val isSelected = style == selected

            item.cardStyle.strokeColor = ContextCompat.getColor(
                requireContext(),
                if (isSelected) R.color.brand_primary else R.color.border
            )
            item.cardStyle.setCardBackgroundColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isSelected) R.color.brand_primary_soft else R.color.surface_container_lowest
                )
            )
            item.tvTitle.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (isSelected) R.color.brand_primary else R.color.text_primary
                )
            )
            item.ivRadio.setBackgroundResource(
                if (isSelected) R.drawable.bg_dot_active else R.drawable.bg_dot_inactive
            )
            item.ivRadio.backgroundTintList = ContextCompat.getColorStateList(
                requireContext(),
                if (isSelected) R.color.brand_primary else R.color.surface_container_highest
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

    companion object {
        private const val STEP = 3
    }
}
