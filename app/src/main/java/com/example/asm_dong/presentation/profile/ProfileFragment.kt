package com.example.asm_dong.presentation.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.asm_dong.R
import com.example.asm_dong.databinding.DialogEditNameBinding
import com.example.asm_dong.databinding.FragmentProfileBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Profile screen: identity hero card, XP tracker, quick stats, upgrade banner
 * and the navigation rows towards achievements, leaderboard and settings.
 */
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding: FragmentProfileBinding get() = requireNotNull(_binding)

    private val viewModel: ProfileViewModel by viewModels { ProfileViewModel.Factory }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rowAchievements.setOnClickListener {
            findNavController().navigate(R.id.action_profile_to_achievements)
        }
        binding.rowLeaderboard.setOnClickListener {
            findNavController().navigate(R.id.action_profile_to_leaderboard)
        }
        binding.rowSettings.setOnClickListener {
            findNavController().navigate(R.id.action_profile_to_settings)
        }
        binding.rowPersonalization.setOnClickListener {
            findNavController().navigate(R.id.action_profile_to_personalization)
        }
        binding.profileName.setOnClickListener { showEditNameDialog() }
        binding.upgradeButton.setOnClickListener {
            Snackbar.make(binding.root, R.string.gami_profile_pro_trial, Snackbar.LENGTH_SHORT).show()
        }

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
                            Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                        }
                    }
                }
                launch {
                    viewModel.content.collect { data -> render(data) }
                }
            }
        }
    }

    private fun showEditNameDialog() {
        val dialogBinding = DialogEditNameBinding.inflate(layoutInflater)
        dialogBinding.nameInput.setText(viewModel.content.value.user?.name.orEmpty())
        dialogBinding.nameInput.setSelection(dialogBinding.nameInput.text?.length ?: 0)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.gami_profile_edit_name_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val text = dialogBinding.nameInput.text?.toString().orEmpty()
                if (text.isBlank()) {
                    dialogBinding.nameLayout.error =
                        getString(R.string.gami_profile_edit_name_empty)
                    return@setOnClickListener
                }
                dialogBinding.nameLayout.error = null
                viewModel.updateName(text)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun render(data: ProfileUiState) {
        val user = data.user ?: return

        binding.profileName.text = user.name
        binding.profileEmail.text = user.email
        binding.levelPill.text = getString(R.string.gami_profile_level_pill, user.level)
        binding.streakPill.text =
            getString(R.string.gami_leaderboard_streak_days, user.streakDays)
        binding.educationPill.text = user.educationLevel.label

        binding.levelBadge.text = user.level.toString()
        binding.tierName.text = data.tierName
        binding.xpProgressText.text = getString(
            R.string.gami_profile_xp_progress,
            user.xp,
            user.xpToNextLevel
        )
        binding.currentTierText.text = getString(R.string.gami_profile_current_tier, user.xp)
        binding.xpToNextText.text = getString(
            R.string.gami_profile_xp_to_next_level,
            (user.xpToNextLevel - user.xp).coerceAtLeast(0),
            user.level + 1
        )
        val percent = if (user.xpToNextLevel > 0) {
            (user.xp * 100 / user.xpToNextLevel).coerceIn(0, 100)
        } else {
            0
        }
        binding.xpProgress.setProgressCompat(percent, true)

        binding.statQuestions.text = data.questionsAsked.toString()
        binding.statAccuracy.text = getString(
            R.string.gami_profile_stat_accuracy_value,
            data.accuracyPercent
        )
        binding.statStreak.text = user.streakDays.toString()

        binding.achievementsSubtitle.text = getString(
            R.string.gami_profile_achievements_sub,
            data.unlockedBadges,
            data.totalBadges
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
