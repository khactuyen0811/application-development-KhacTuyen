package com.example.asm_dong.presentation.practice.taking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentQuizTakingBinding
import kotlinx.coroutines.launch

/**
 * Screen running an active quiz session: countdown timer, step progress bar,
 * question card with multiple-choice options and the next/submit actions.
 */
class QuizTakingFragment : Fragment() {

    private var _binding: FragmentQuizTakingBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val viewModel: QuizTakingViewModel by viewModels()

    private lateinit var optionAdapter: QuizOptionAdapter
    private val segmentViews = mutableListOf<View>()
    private var hasNavigated = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentQuizTakingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hasNavigated = false

        setupList()
        setupActions()

        observeState()
    }

    private fun setupList() {
        optionAdapter = QuizOptionAdapter { optionIndex ->
            val question = viewModel.currentQuestion() ?: return@QuizOptionAdapter
            viewModel.selectAnswer(question.index, optionIndex)
        }
        binding.rvOptions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOptions.adapter = optionAdapter
    }

    private fun setupActions() {
        binding.btnClose.setOnClickListener { findNavController().navigateUp() }
        binding.btnPrevious.setOnClickListener { viewModel.goPrevious() }
        binding.btnNext.setOnClickListener {
            val question = viewModel.currentQuestion()
            if (question == null) {
                viewModel.submitQuiz()
            } else if (viewModel.currentIndex.value == viewModel.totalQuestions() - 1) {
                viewModel.submitQuiz()
            } else {
                viewModel.goNext()
            }
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.quiz.collect { quiz ->
                        if (quiz != null) {
                            binding.txtXp.text =
                                getString(R.string.practice_quiz_xp, quiz.xpReward)
                            binding.txtSubject.text = quiz.subjectName
                            binding.txtMetaSubject.text = quiz.subjectName
                            buildSegments(quiz.questions.size)
                            renderQuestion()
                        }
                    }
                }
                launch {
                    viewModel.level.collect { level ->
                        if (level != null) {
                            binding.txtLevel.text = getString(R.string.practice_quiz_level, level)
                        }
                    }
                }
                launch {
                    viewModel.currentIndex.collect { renderQuestion() }
                }
                launch {
                    viewModel.answers.collect {
                        renderSegments()
                        updateActions()
                    }
                }
                launch {
                    viewModel.remainingSeconds.collect { seconds ->
                        val minutes = seconds / 60
                        val rest = seconds % 60
                        binding.txtTimer.text = getString(
                            R.string.practice_quiz_timer,
                            minutes,
                            rest
                        )
                    }
                }
                launch {
                    viewModel.isSubmitting.collect { submitting ->
                        binding.btnNext.isEnabled = !submitting
                        binding.btnPrevious.isEnabled = !submitting
                    }
                }
                launch {
                    viewModel.result.collect {
                        if (!hasNavigated) {
                            hasNavigated = true
                            findNavController().navigate(R.id.action_quizTaking_to_quizResult)
                        }
                    }
                }
            }
        }
    }

    private fun renderQuestion() {
        val question = viewModel.currentQuestion() ?: return
        val quiz = viewModel.quiz.value ?: return

        binding.txtQuestion.text = question.text
        binding.txtMetaDifficulty.text =
            getString(R.string.practice_quiz_difficulty, quiz.difficulty)
        binding.txtChapter.text = question.type.label

        optionAdapter.submit(question.options, viewModel.answers.value[question.index])

        binding.txtQuestionProgress.text = getString(
            R.string.practice_quiz_question_progress,
            viewModel.currentIndex.value + 1,
            viewModel.totalQuestions()
        )

        val answered = viewModel.answers.value.size
        val total = viewModel.totalQuestions()
        val percent = if (total == 0) 0 else answered * 100 / total
        binding.txtAnswered.text = getString(R.string.practice_quiz_answered, percent)

        binding.btnPrevious.isEnabled = viewModel.currentIndex.value > 0 && !viewModel.isSubmitting.value
        updateActions()
        renderSegments()
    }

    private fun updateActions() {
        val question = viewModel.currentQuestion()
        val answered = question?.let { viewModel.answers.value.containsKey(it.index) } ?: false
        val isLast = viewModel.currentIndex.value == viewModel.totalQuestions() - 1
        binding.btnNext.isEnabled = answered && !viewModel.isSubmitting.value
        binding.btnNext.setText(
            if (isLast) R.string.practice_quiz_submit else R.string.practice_quiz_next
        )
    }

    private fun buildSegments(count: Int) {
        binding.segmentContainer.removeAllViews()
        segmentViews.clear()
        if (count <= 0) return

        repeat(count) { index ->
            val segment = View(requireContext())
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            if (index < count - 1) params.marginEnd = resources.getDimensionPixelSize(R.dimen.space_xs)
            segment.layoutParams = params
            segment.setBackgroundResource(R.drawable.bg_dot_inactive)
            binding.segmentContainer.addView(segment)
            segmentViews.add(segment)
        }
        renderSegments()
    }

    private fun renderSegments() {
        val current = viewModel.currentIndex.value
        val answers = viewModel.answers.value
        segmentViews.forEachIndexed { index, segment ->
            val colorRes = when {
                answers.containsKey(index) -> R.color.brand_primary
                index == current -> R.color.brand_amber
                else -> R.color.surface_container
            }
            segment.backgroundTintList =
                ContextCompat.getColorStateList(requireContext(), colorRes)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvOptions.adapter = null
        segmentViews.clear()
        _binding = null
    }
}
