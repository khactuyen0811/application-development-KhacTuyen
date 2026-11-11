package com.example.asm_dong.presentation.gamification.leaderboard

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentLeaderboardBinding
import com.example.asm_dong.databinding.ItemPodiumBinding
import com.example.asm_dong.domain.model.LeaderboardEntry
import kotlinx.coroutines.launch

/**
 * Leaderboard screen: league countdown, scope filter, top-3 podium, highlighted
 * current-user row and the ranked list below.
 */
class LeaderboardFragment : Fragment() {

    private var _binding: FragmentLeaderboardBinding? = null
    private val binding: FragmentLeaderboardBinding get() = requireNotNull(_binding)

    private val viewModel: LeaderboardViewModel by viewModels { LeaderboardViewModel.Factory }

    private val leaderboardAdapter = LeaderboardAdapter()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLeaderboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backButton.setOnClickListener { findNavController().navigateUp() }

        binding.leaderboardList.layoutManager = LinearLayoutManager(requireContext())
        binding.leaderboardList.adapter = leaderboardAdapter

        binding.scopeGlobal.setOnClickListener { viewModel.selectScope(LeaderboardScope.GLOBAL) }
        binding.scopeFriends.setOnClickListener { viewModel.selectScope(LeaderboardScope.FRIENDS) }
        binding.scopeSchool.setOnClickListener { viewModel.selectScope(LeaderboardScope.SCHOOL) }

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
                            binding.emptyLabel.text = message
                            binding.emptyLabel.isVisible = true
                        }
                    }
                }
                launch {
                    viewModel.content.collect { data -> render(data) }
                }
            }
        }
    }

    private fun render(data: LeaderboardUiState) {
        applyScopeSelection(data.scope)
        binding.leagueWeek.text = getString(R.string.gami_leaderboard_week, data.week)
        binding.countdownText.text = getString(R.string.gami_leaderboard_resets, data.countdown)
        binding.topStudentsLabel.text =
            getString(R.string.gami_leaderboard_top_students, data.rows.size)

        renderPodium(data.podium)
        renderCurrentUser(data)

        leaderboardAdapter.submitList(data.rows)
        if (data.rows.isEmpty()) {
            binding.emptyLabel.isVisible = true
            binding.emptyLabel.text = getString(R.string.gami_leaderboard_empty)
        }
    }

    private fun applyScopeSelection(scope: LeaderboardScope) {
        val buttons = listOf(
            LeaderboardScope.GLOBAL to binding.scopeGlobal,
            LeaderboardScope.FRIENDS to binding.scopeFriends,
            LeaderboardScope.SCHOOL to binding.scopeSchool
        )
        buttons.forEach { (itemScope, button) ->
            val selected = itemScope == scope
            button.backgroundTintList = ContextCompat.getColorStateList(
                requireContext(),
                if (selected) R.color.brand_primary_soft else android.R.color.transparent
            )
            button.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    if (selected) R.color.brand_primary else R.color.text_secondary
                )
            )
        }
    }

    private fun renderPodium(podium: List<LeaderboardEntry>) {
        val second = podium.getOrNull(1)
        val first = podium.getOrNull(0)
        val third = podium.getOrNull(2)

        bindPodium(binding.podiumSecond, second, isWinner = false)
        bindPodium(binding.podiumFirst, first, isWinner = true)
        bindPodium(binding.podiumThird, third, isWinner = false)
    }

    private fun bindPodium(podium: ItemPodiumBinding, entry: LeaderboardEntry?, isWinner: Boolean) {
        if (entry == null) {
            podium.root.isVisible = false
            return
        }
        podium.root.isVisible = true
        podium.podiumName.text = entry.name
        podium.podiumXp.text = getString(R.string.gami_leaderboard_xp_format, entry.xp)
        podium.podiumRank.text = getString(R.string.gami_leaderboard_rank_format, entry.rank)
        podium.podiumCrown.isVisible = isWinner

        val avatarSize = if (isWinner) R.dimen.avatar_size_lg else R.dimen.avatar_size_md
        val params = podium.podiumAvatarFrame.layoutParams
        params.width = resources.getDimensionPixelSize(avatarSize)
        params.height = params.width
        podium.podiumAvatarFrame.layoutParams = params

        val avatarTint = if (isWinner) R.color.brand_amber_text else R.color.text_secondary
        podium.podiumAvatar.imageTintList = ContextCompat.getColorStateList(requireContext(), avatarTint)
        val frameBackground = if (isWinner) {
            R.drawable.ic_gami_bg_circle_amber
        } else {
            R.drawable.ic_gami_bg_circle
        }
        podium.podiumAvatarFrame.setBackgroundResource(frameBackground)

        val rankBackground = if (isWinner) {
            R.drawable.ic_gami_bg_pill_amber
        } else {
            R.drawable.ic_gami_bg_pill_soft
        }
        podium.podiumRank.setBackgroundResource(rankBackground)
        podium.podiumRank.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (isWinner) R.color.brand_amber_text else R.color.on_surface
            )
        )
    }

    private fun renderCurrentUser(data: LeaderboardUiState) {
        val entry = data.currentUser
        if (entry == null) {
            binding.currentUserCard.isVisible = false
            return
        }
        binding.currentUserCard.isVisible = true
        binding.currentUserRank.text =
            getString(R.string.gami_leaderboard_rank_format, entry.rank)
        binding.currentUserName.text = entry.name
        binding.currentUserStreak.text =
            getString(R.string.gami_leaderboard_streak_days, data.currentUserStreakDays)
        binding.currentUserXp.text = getString(R.string.gami_leaderboard_xp_value, entry.xp)
    }

    override fun onDestroyView() {
        binding.leaderboardList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
