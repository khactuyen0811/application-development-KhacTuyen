package com.example.asm_dong.presentation.auth.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.widget.ViewPager2
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentOnboardingBinding
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.launch

/**
 * Onboarding carousel introducing the core value propositions of the app.
 * The user can skip the flow, page through the slides and finally reach the
 * registration or login screens.
 */
class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding

    private val viewModel: OnboardingViewModel by viewModels()

    private var adapter: OnboardingAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentOnboardingBinding.inflate(inflater, container, false)
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupPager()
        setupDots()
        setupActions()
        observeState()
    }

    private fun setupPager() {
        val pager = binding?.pager ?: return
        adapter = OnboardingAdapter(OnboardingViewModel.slides)
        pager.adapter = adapter
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                viewModel.onPageSelected(position)
                updateDots(position)
            }
        })
    }

    private fun setupDots() {
        val dotsRow = binding?.dotsRow ?: return
        dotsRow.removeAllViews()
        val size = OnboardingViewModel.slides.size
        for (index in 0 until size) {
            val dot = View(requireContext())
            dot.layoutParams = dotLayoutParams(index == 0)
            dot.setBackgroundResource(
                if (index == 0) R.drawable.bg_dot_active else R.drawable.bg_dot_inactive
            )
            dotsRow.addView(dot)
        }
    }

    private fun updateDots(selected: Int) {
        val dotsRow = binding?.dotsRow ?: return
        for (index in 0 until dotsRow.childCount) {
            val dot = dotsRow.getChildAt(index)
            dot.layoutParams = dotLayoutParams(index == selected)
            dot.setBackgroundResource(
                if (index == selected) R.drawable.bg_dot_active else R.drawable.bg_dot_inactive
            )
        }
    }

    private fun dotLayoutParams(isActive: Boolean): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            dp(if (isActive) ACTIVE_DOT_WIDTH else DOT_SIZE),
            dp(DOT_SIZE)
        ).apply { marginEnd = dp(DOT_GAP) }

    private fun setupActions() {
        binding?.skipText?.setOnClickListener {
            navigateTo(R.id.action_onboarding_to_register)
        }
        binding?.loginLink?.setOnClickListener {
            navigateTo(R.id.action_onboarding_to_login)
        }
        binding?.primaryButton?.setOnClickListener {
            val pager = binding?.pager ?: return@setOnClickListener
            val current = pager.currentItem
            if (current < OnboardingViewModel.slides.lastIndex) {
                pager.currentItem = current + 1
            } else {
                navigateTo(R.id.action_onboarding_to_register)
            }
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        is UiState.Success -> {
                            val isLast = state.data.currentPage == state.data.slides.lastIndex
                            binding?.primaryButton?.setText(
                                if (isLast) R.string.auth_onboarding_get_started
                                else R.string.auth_onboarding_next
                            )
                        }

                        is UiState.Error -> Unit
                        is UiState.Loading -> Unit
                    }
                }
            }
        }
    }

    private fun navigateTo(actionId: Int) {
        if (!isAdded) return
        findNavController().navigate(actionId)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        binding?.pager?.let { it.adapter = null }
        adapter = null
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val DOT_SIZE = 8
        const val ACTIVE_DOT_WIDTH = 24
        const val DOT_GAP = 8
    }
}
