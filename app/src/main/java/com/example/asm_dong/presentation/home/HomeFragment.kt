package com.example.asm_dong.presentation.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.doOnLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentHomeBinding
import com.example.asm_dong.presentation.common.UiState
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Home dashboard: greeting, level/XP progress, the "Ask AI" hero card,
 * quick access shortcuts and the 2x2 statistics grid.
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentHomeBinding.inflate(inflater, container, false)
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setUpActions()
        observeState()
    }

    private fun setUpActions() {
        binding?.cardAskAi?.setOnClickListener { navigateToChat() }
        binding?.buttonHeroAsk?.setOnClickListener { navigateToChat() }
        binding?.quickAsk?.setOnClickListener { navigateToChat() }
        binding?.quickScan?.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_cameraScanner)
        }
        binding?.quickPractice?.setOnClickListener {
            findNavController().navigate(R.id.action_home_to_practiceGenerator)
        }
        binding?.quickBookmarks?.setOnClickListener {
            Snackbar.make(requireView(), R.string.core_home_bookmarks_toast, Snackbar.LENGTH_SHORT)
                .show()
        }
    }

    private fun navigateToChat() {
        findNavController().navigate(R.id.action_home_to_aiChat)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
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
        }
    }

    private fun render(data: HomeUiData) {
        val user = data.user
        val currentBinding = binding ?: return

        currentBinding.textGreeting.text = when (data.greeting) {
            Greeting.MORNING -> getString(R.string.core_home_greeting_morning, user.name)
            Greeting.AFTERNOON -> getString(R.string.core_home_greeting_afternoon, user.name)
            Greeting.EVENING -> getString(R.string.core_home_greeting_evening, user.name)
        }
        currentBinding.textStreak.text = getString(R.string.core_home_streak, user.streakDays)
        currentBinding.textLevel.text = getString(R.string.core_home_level, user.level)
        currentBinding.textXpProgress.text =
            getString(R.string.core_home_xp_progress, user.xp, user.xpToNextLevel)

        val remaining = (user.xpToNextLevel - user.xp).coerceAtLeast(0)
        currentBinding.textXpToNext.text =
            getString(R.string.core_home_xp_to_next, remaining, user.level + 1)

        currentBinding.xpTrack.doOnLayout { track ->
            val ratio = if (user.xpToNextLevel <= 0) 0f else user.xp.toFloat() / user.xpToNextLevel
            currentBinding.xpBar.layoutParams = currentBinding.xpBar.layoutParams.apply {
                width = (track.width * ratio.coerceIn(0f, 1f)).toInt()
            }
        }

        val stats = data.stats
        currentBinding.statQuestions.text =
            getString(R.string.core_home_stat_questions_value, stats.questionsAsked)
        currentBinding.statAccuracy.text =
            getString(R.string.core_home_stat_accuracy_value, stats.quizAccuracyPercent)
        currentBinding.statMinutes.text =
            getString(R.string.core_home_stat_minutes_value, stats.minutesToday)
        currentBinding.statBookmarks.text =
            getString(R.string.core_home_stat_bookmarks_value, stats.bookmarks)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
