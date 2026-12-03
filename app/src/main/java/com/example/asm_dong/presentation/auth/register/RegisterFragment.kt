package com.example.asm_dong.presentation.auth.register

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentRegisterBinding
import com.example.asm_dong.presentation.common.UiState
import com.example.asm_dong.presentation.setup.twofactor.TwoFactorAuthMode
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Registration screen. Collects the student details, validates them locally and
 * creates the account through the authentication repository.
 */
class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding

    private val viewModel: RegisterViewModel by viewModels()

    private var hasNavigated = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentRegisterBinding.inflate(inflater, container, false)
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding?.nameInput?.requestFocus()
        setupActions()
        observeState()
        observeErrors()
    }

    private fun setupActions() {
        binding?.submitButton?.setOnClickListener {
            viewModel.register(
                name = binding?.nameInput?.text?.toString().orEmpty(),
                email = binding?.emailInput?.text?.toString().orEmpty(),
                password = binding?.passwordInput?.text?.toString().orEmpty(),
                confirmPassword = binding?.confirmPasswordInput?.text?.toString().orEmpty(),
                termsAccepted = binding?.termsCheckBox?.isChecked == true
            )
        }
        binding?.signInLink?.setOnClickListener {
            if (!isAdded) return@setOnClickListener
            findNavController().navigate(R.id.action_register_to_login)
        }
        binding?.googleButton?.setOnClickListener {
            showSocialNotAvailable()
        }
        binding?.appleButton?.setOnClickListener {
            showSocialNotAvailable()
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    when (state) {
                        is UiState.Loading -> setLoading(true)
                        is UiState.Success -> {
                            setLoading(false)
                            if (state.data.id.isNotEmpty() && !hasNavigated) {
                                hasNavigated = true
                                navigateToHome()
                            }
                        }

                        is UiState.Error -> {
                            setLoading(false)
                            showMessage(state.message)
                        }
                    }
                }
            }
        }
    }

    private fun observeErrors() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.errors.collect { errors ->
                    binding?.nameLayout?.let { it.error = errors.nameError?.let { res -> getString(res) } }
                    binding?.emailLayout?.let { it.error = errors.emailError?.let { res -> getString(res) } }
                    binding?.passwordLayout?.let { it.error = errors.passwordError?.let { res -> getString(res) } }
                    binding?.confirmPasswordLayout?.let {
                        it.error = errors.confirmError?.let { res -> getString(res) }
                    }
                    binding?.termsCheckBox?.let { it.error = errors.termsError?.let { res -> getString(res) } }
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding?.submitButton?.isEnabled = !isLoading
        binding?.submitButton?.setText(
            if (isLoading) R.string.auth_register_submitting else R.string.auth_register_submit
        )
    }

    private fun showSocialNotAvailable() {
        showMessage(getString(R.string.auth_error_generic))
    }

    private fun showMessage(message: String) {
        val root = binding?.root ?: return
        Snackbar.make(root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun navigateToHome() {
        if (!isAdded) return
        findNavController().navigate(R.id.action_register_to_home)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
