package com.example.asm_dong.presentation.practice.generator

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
import com.example.asm_dong.databinding.FragmentPracticeGeneratorBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

/**
 * Screen letting the student configure and launch an AI generated practice quiz.
 *
 * The configuration lives in [PracticeGeneratorViewModel]; once the quiz is
 * ready the screen navigates to the quiz taking screen.
 */
class PracticeGeneratorFragment : Fragment() {

    private var _binding: FragmentPracticeGeneratorBinding? = null
    private val binding get() = requireNotNull(_binding)

    private val viewModel: PracticeGeneratorViewModel by viewModels()

    private var hasNavigated = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPracticeGeneratorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hasNavigated = false

        buildSubjectChips()
        buildTopicChips()
        setupDifficultyCards()
        setupCountAndTimer()
        setupActions()

        observeState()
    }

    private fun buildSubjectChips() {
        binding.subjectContainer.removeAllViews()
        viewModel.subjects.value.forEach { subject ->
            val chip = createChip(subject.name)
            chip.setChipIconResource(R.drawable.ic_school)
            chip.setOnClickListener {
                viewModel.selectSubject(subject.name)
                renderSubjects()
            }
            binding.subjectContainer.addView(chip)
        }
        renderSubjects()
    }

    private fun buildTopicChips() {
        binding.topicContainer.removeAllViews()
        viewModel.topics.forEach { topic ->
            val chip = createChip(topic)
            chip.setChipIconResource(R.drawable.ic_practice_target)
            chip.setOnClickListener {
                viewModel.selectTopic(topic)
                renderTopics()
            }
            binding.topicContainer.addView(chip)
        }
        renderTopics()
    }

    private fun createChip(label: String): Chip {
        val chip = Chip(requireContext())
        chip.text = label
        chip.isCheckable = false
        chip.isClickable = true
        chip.chipMinHeight = resources.getDimension(R.dimen.chip_height)
        chip.setEnsureMinTouchTargetSize(false)
        chip.setTextAppearanceResource(R.style.TextAppearance_ASMDong_LabelMd)
        return chip
    }

    private fun renderSubjects() {
        val selected = viewModel.selectedSubject.value
        for (index in 0 until binding.subjectContainer.childCount) {
            val chip = binding.subjectContainer.getChildAt(index) as? Chip ?: continue
            val isSelected = selected != null && chip.text.toString() == selected
            styleChip(chip, isSelected)
        }
    }

    private fun renderTopics() {
        val selected = viewModel.selectedTopic.value
        for (index in 0 until binding.topicContainer.childCount) {
            val chip = binding.topicContainer.getChildAt(index) as? Chip ?: continue
            val isSelected = chip.text.toString() == selected
            styleChip(chip, isSelected)
            chip.setChipIconResource(
                if (isSelected) R.drawable.ic_practice_check_circle else R.drawable.ic_practice_target
            )
        }
    }

    private fun styleChip(chip: Chip, isSelected: Boolean) {
        if (isSelected) {
            chip.setChipBackgroundColorResource(R.color.brand_primary)
            chip.setChipStrokeColorResource(R.color.brand_primary)
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.on_primary))
            chip.chipIconTint = ContextCompat.getColorStateList(requireContext(), R.color.on_primary)
        } else {
            chip.setChipBackgroundColorResource(R.color.surface_container_high)
            chip.setChipStrokeColorResource(R.color.border)
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            chip.chipIconTint = ContextCompat.getColorStateList(requireContext(), R.color.text_secondary)
        }
    }

    private fun setupDifficultyCards() {
        binding.diffEasy.setOnClickListener { viewModel.selectDifficulty(Difficulty.EASY) }
        binding.diffMedium.setOnClickListener { viewModel.selectDifficulty(Difficulty.MEDIUM) }
        binding.diffHard.setOnClickListener { viewModel.selectDifficulty(Difficulty.HARD) }
        renderDifficulty()
    }

    private fun renderDifficulty() {
        val current = viewModel.difficulty.value
        val easy = current == Difficulty.EASY
        val medium = current == Difficulty.MEDIUM
        val hard = current == Difficulty.HARD

        styleDifficultyCard(binding.diffEasy, binding.diffEasyMark, easy)
        styleDifficultyCard(binding.diffMedium, binding.diffMediumMark, medium)
        styleDifficultyCard(binding.diffHard, binding.diffHardMark, hard)
    }

    private fun styleDifficultyCard(card: View, mark: View, isSelected: Boolean) {
        card.setBackgroundResource(if (isSelected) R.drawable.bg_soft_primary else R.drawable.bg_input)
        mark.visibility = if (isSelected) View.VISIBLE else View.INVISIBLE
    }

    private fun setupCountAndTimer() {
        binding.optCount5.setOnClickListener { viewModel.selectQuestionCount(5) }
        binding.optCount10.setOnClickListener { viewModel.selectQuestionCount(10) }
        binding.optCount15.setOnClickListener { viewModel.selectQuestionCount(15) }

        binding.optTimer5.setOnClickListener { viewModel.selectTimerMinutes(5) }
        binding.optTimer10.setOnClickListener { viewModel.selectTimerMinutes(10) }
        binding.optTimer15.setOnClickListener { viewModel.selectTimerMinutes(15) }

        renderCountAndTimer()
    }

    private fun renderCountAndTimer() {
        stylePill(binding.optCount5, viewModel.questionCount.value == 5)
        stylePill(binding.optCount10, viewModel.questionCount.value == 10)
        stylePill(binding.optCount15, viewModel.questionCount.value == 15)

        stylePill(binding.optTimer5, viewModel.timerMinutes.value == 5)
        stylePill(binding.optTimer10, viewModel.timerMinutes.value == 10)
        stylePill(binding.optTimer15, viewModel.timerMinutes.value == 15)
    }

    private fun stylePill(pill: TextView, isSelected: Boolean) {
        pill.setBackgroundResource(if (isSelected) R.drawable.bg_dot_active else R.drawable.bg_input)
        pill.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (isSelected) R.color.on_primary else R.color.text_secondary
            )
        )
    }

    private fun setupActions() {
        binding.btnGenerate.setOnClickListener { viewModel.generateQuiz() }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.subjects.collect { buildSubjectChips() }
                }
                launch {
                    viewModel.selectedSubject.collect { renderSubjects() }
                }
                launch {
                    viewModel.selectedTopic.collect { renderTopics() }
                }
                launch {
                    viewModel.difficulty.collect { renderDifficulty() }
                }
                launch {
                    viewModel.questionCount.collect { renderCountAndTimer() }
                }
                launch {
                    viewModel.timerMinutes.collect { renderCountAndTimer() }
                }
                launch {
                    viewModel.isGenerating.collect { generating ->
                        binding.btnGenerate.isEnabled = !generating
                        binding.btnGenerate.text = getString(
                            if (generating) R.string.practice_generator_generating
                            else R.string.practice_generator_generate
                        )
                    }
                }
                launch {
                    viewModel.errorMessage.collect { message ->
                        if (message != null) {
                            viewModel.consumeError()
                            binding.txtGeneratorHint.setText(R.string.practice_generator_error)
                        }
                    }
                }
                launch {
                    viewModel.generatedQuiz.collect {
                        if (!hasNavigated) {
                            hasNavigated = true
                            findNavController().navigate(R.id.action_practiceGenerator_to_quizTaking)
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
}
