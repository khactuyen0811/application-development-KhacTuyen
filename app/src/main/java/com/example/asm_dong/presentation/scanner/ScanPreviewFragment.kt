package com.example.asm_dong.presentation.scanner

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentScanPreviewBinding
import com.example.asm_dong.domain.model.ScanResult
import com.example.asm_dong.presentation.common.UiState
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Preview of the scanned problem: the recognized text, the quick solution with
 * its step-by-step breakdown and the AI mentor commentary, plus the two
 * follow-up actions (ask AI / practice).
 */
class ScanPreviewFragment : Fragment() {

    private var _binding: FragmentScanPreviewBinding? = null
    private val binding get() = _binding

    private val viewModel: ScanPreviewViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentScanPreviewBinding.inflate(inflater, container, false)
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding?.buttonBack?.setOnClickListener { findNavController().navigateUp() }
        binding?.buttonBookmark?.setOnClickListener {
            viewModel.toggleBookmark()
            Snackbar.make(requireView(), R.string.core_preview_bookmark_added, Snackbar.LENGTH_SHORT)
                .show()
        }
        binding?.buttonShare?.setOnClickListener {
            Snackbar.make(requireView(), R.string.core_preview_share, Snackbar.LENGTH_SHORT).show()
        }
        binding?.buttonRetake?.setOnClickListener { findNavController().navigateUp() }
        binding?.buttonAskFollowUp?.setOnClickListener {
            findNavController().navigate(R.id.action_scanPreview_to_aiChat)
        }
        binding?.buttonPractice?.setOnClickListener {
            findNavController().navigate(R.id.action_scanPreview_to_practiceGenerator)
        }
        binding?.buttonThumbUp?.setOnClickListener { showFeedbackThanks() }
        binding?.buttonThumbDown?.setOnClickListener { showFeedbackThanks() }

        observeState()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        when (state) {
                            is UiState.Loading -> Unit
                            is UiState.Success -> render(state.data)
                            is UiState.Error -> Snackbar.make(
                                requireView(),
                                state.message,
                                Snackbar.LENGTH_LONG
                            ).show()
                        }
                    }
                }
                launch {
                    viewModel.bookmarked.collect { bookmarked ->
                        binding?.buttonBookmark?.imageTintList = ContextCompat.getColorStateList(
                            requireContext(),
                            if (bookmarked) R.color.brand_primary else R.color.text_secondary
                        )
                    }
                }
            }
        }
    }

    private fun render(result: ScanResult) {
        val currentBinding = binding ?: return

        currentBinding.textSubjectName.text = result.subjectName
        currentBinding.textSubjectChip.text = result.subjectName
        currentBinding.textOcr.text = result.ocrText
        currentBinding.textOcrConfidence.text =
            getString(R.string.core_preview_ocr_confidence, result.confidencePercent)
        currentBinding.textFinalAnswer.text = result.finalAnswer
        currentBinding.textCommentary.text = result.commentary

        currentBinding.containerSteps.removeAllViews()
        result.steps.forEachIndexed { index, step ->
            val row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_scan_step, currentBinding.containerSteps, false)
            row.findViewById<TextView>(R.id.textStepNumber).text = (index + 1).toString()
            row.findViewById<TextView>(R.id.textStepTitle).text =
                getString(R.string.core_preview_step_format, index + 1)
            row.findViewById<TextView>(R.id.textStepContent).text = step
            currentBinding.containerSteps.addView(row)
        }
    }

    private fun showFeedbackThanks() {
        Snackbar.make(requireView(), R.string.core_preview_feedback_thanks, Snackbar.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
