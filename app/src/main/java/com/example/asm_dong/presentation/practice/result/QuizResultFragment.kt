package com.example.asm_dong.presentation.practice.result

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentQuizResultBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Screen showing the outcome of a finished quiz: score ring, reward summary,
 * per-question breakdown and the follow-up actions.
 */
class QuizResultFragment : Fragment() {

    private var _binding: FragmentQuizResultBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val viewModel: QuizResultViewModel by viewModels()
    private val breakdownAdapter = QuizBreakdownAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuizResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvBreakdown.layoutManager = LinearLayoutManager(requireContext())
        binding.rvBreakdown.adapter = breakdownAdapter

        setupActions()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.result.collect { result -> result?.let { render(it) } }
                }
                launch {
                    viewModel.errorMessage.collect { message ->
                        if (message != null) {
                            Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    private fun setupActions() {
        binding.btnTryAgain.setOnClickListener {
            findNavController().navigate(R.id.action_quizResult_to_quizTaking)
        }
        binding.btnViewProgress.setOnClickListener {
            findNavController().navigate(R.id.action_quizResult_to_progressAnalytics)
        }
        binding.btnBackHome.setOnClickListener {
            findNavController().navigate(R.id.action_quizResult_to_home)
        }
    }

    private fun render(result: com.example.asm_dong.domain.model.QuizResult) {
        binding.gaugeScore.setPercent(result.accuracyPercent)
        binding.gaugeScore.setCaption(
            getString(
                R.string.practice_result_score_sub,
                result.correctCount,
                result.totalQuestions
            )
        )

        binding.txtStatCorrect.text = "${result.correctCount} / ${result.totalQuestions}"
        binding.txtStatTime.text = formatTime(result.timeSpentSeconds)
        binding.txtStatXp.text = "+${result.xpEarned} XP"
        binding.txtStatStreak.text = getString(R.string.practice_result_days, result.currentStreakDays)
        binding.txtBreakdownTotal.text =
            getString(R.string.practice_result_total_questions, result.totalQuestions)

        val subject = result.subjectName.ifBlank { "Practice" }
            .replaceFirstChar { it.uppercase() }
        binding.txtCompletedBadge.text = getString(
            R.string.practice_result_badge,
            subject,
            "01"
        )

        breakdownAdapter.submit(result.breakdown)
    }

    private fun formatTime(totalSeconds: Int): String {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvBreakdown.adapter = null
        _binding = null
    }
}
