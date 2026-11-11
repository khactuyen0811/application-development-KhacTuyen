package com.example.asm_dong.presentation.auth.splash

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
import com.example.asm_dong.databinding.FragmentSplashBinding
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Splash screen shown when the app starts. It renders the brand identity and a
 * short progress sequence, then automatically navigates to the onboarding flow.
 */
class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding

    private val viewModel: SplashViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentSplashBinding.inflate(inflater, container, false)
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        observeState()
        runBootstrapSequence()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        is UiState.Loading -> {
                            binding?.progressBar?.let { it.isVisible = true }
                        }

                        is UiState.Success -> {
                            binding?.progressBar?.let { progress ->
                                progress.isVisible = true
                                progress.setProgressCompat(state.data.progress, true)
                            }
                            binding?.statusText?.setText(state.data.messageRes)
                        }

                        is UiState.Error -> {
                            binding?.statusText?.setText(state.message)
                        }
                    }
                }
            }
        }
    }

    /**
     * Plays the staged progress animation and navigates to onboarding afterwards.
     * The coroutine is bound to the view lifecycle so it is cancelled as soon as
     * the view is destroyed.
     */
    private fun runBootstrapSequence() {
        viewLifecycleOwner.lifecycleScope.launch {
            repeat(STAGE_MESSAGES_DELAY.size) { index ->
                delay(STAGE_MESSAGES_DELAY[index])
                viewModel.advanceTo(index)
            }
            delay(NAVIGATE_DELAY)
            if (!isAdded) return@launch
            val action = if (viewModel.isLoggedIn()) {
                R.id.action_splash_to_home
            } else {
                R.id.action_splash_to_onboarding
            }
            findNavController().navigate(action)
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        val STAGE_MESSAGES_DELAY = listOf(400L, 500L)
        const val NAVIGATE_DELAY = 600L
    }
}
