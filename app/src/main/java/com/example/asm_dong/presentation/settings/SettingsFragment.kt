package com.example.asm_dong.presentation.settings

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
import com.example.asm_dong.databinding.FragmentSettingsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Settings screen: account header, notification preferences, appearance,
 * about information, chat history cleanup and logout.
 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding: FragmentSettingsBinding get() = requireNotNull(_binding)

    private val viewModel: SettingsViewModel by viewModels { SettingsViewModel.Factory }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.backButton.setOnClickListener { findNavController().navigateUp() }

        binding.switchDaily.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setDailyNotifications(isChecked)
        }
        binding.switchStudy.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setStudyReminders(isChecked)
        }
        binding.switchResults.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setResultNotifications(isChecked)
        }

        binding.rowTheme.setOnClickListener { viewModel.cycleTheme() }
        binding.rowClearChat.setOnClickListener { showClearChatDialog() }
        binding.rowLogout.setOnClickListener { viewModel.logout() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.isLoading.collect { loading ->
                        binding.loadingIndicator.isVisible = loading
                    }
                }
                launch {
                    viewModel.user.collect { user -> renderUser(user) }
                }
                launch {
                    viewModel.preferences.collect { prefs -> renderPreferences(prefs) }
                }
                launch {
                    viewModel.events.collect { event -> handleEvent(event) }
                }
            }
        }
    }

    private fun renderUser(user: com.example.asm_dong.domain.model.User?) {
        if (user == null) return
        binding.topBarUserName.text = user.name
        binding.accountName.text = user.name
        binding.accountEmail.text = user.email
        binding.accountLevelPill.text =
            getString(R.string.gami_achievements_level_badge, user.level)
        binding.footerSub.text = getString(
            R.string.gami_settings_footer_sub,
            getString(R.string.gami_settings_version_value)
        )
    }

    private fun renderPreferences(prefs: SettingsPreferences) {
        if (binding.switchDaily.isChecked != prefs.dailyNotifications) {
            binding.switchDaily.isChecked = prefs.dailyNotifications
        }
        if (binding.switchStudy.isChecked != prefs.studyReminders) {
            binding.switchStudy.isChecked = prefs.studyReminders
        }
        if (binding.switchResults.isChecked != prefs.resultNotifications) {
            binding.switchResults.isChecked = prefs.resultNotifications
        }
        binding.themeValue.text = prefs.theme
    }

    private fun handleEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.ChatHistoryCleared -> {
                Snackbar.make(
                    binding.root,
                    R.string.gami_settings_clear_done,
                    Snackbar.LENGTH_SHORT
                ).show()
            }
            is SettingsEvent.LoggedOut -> {
                findNavController().navigate(R.id.action_settings_to_splash)
            }
        }
    }

    private fun showClearChatDialog() {
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.gami_settings_clear_confirm_title)
            .setMessage(R.string.gami_settings_clear_confirm_body)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.gami_settings_clear_confirm_action) { dialog, _ ->
                dialog.dismiss()
                viewModel.clearChatHistory()
            }
            .create()
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(R.drawable.ic_gami_bg_dialog)
        }
        dialog.show()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
