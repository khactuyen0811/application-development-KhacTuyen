package com.example.asm_dong.presentation.auth.login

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
import com.example.asm_dong.databinding.FragmentLoginBinding
import com.example.asm_dong.presentation.common.UiState
import com.example.asm_dong.presentation.setup.twofactor.TwoFactorAuthMode
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Login screen. Validates the credentials locally and signs the student in
 * through the authentication repository.
 */
class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding

    private val viewModel: LoginViewModel by viewModels()

    private var hasNavigated = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentLoginBinding.inflate(inflater, container, false)
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupActions()
        observeState()
        observeErrors()
    }

    private fun setupActions() {
        binding?.submitButton?.setOnClickListener {
            viewModel.login(
                email = binding?.emailInput?.text?.toString().orEmpty(),
                password = binding?.passwordInput?.text?.toString().orEmpty(),
                rememberMe = binding?.rememberCheckBox?.isChecked == true
            )
        }
        binding?.registerLink?.setOnClickListener {
            if (!isAdded) return@setOnClickListener
            findNavController().navigate(R.id.action_login_to_register)
        }
        binding?.forgotPasswordLink?.setOnClickListener {
            showMessage(getString(R.string.auth_error_generic))
        }
        binding?.googleButton?.setOnClickListener {
            showMessage(getString(R.string.auth_error_generic))
        }
        binding?.appleButton?.setOnClickListener {
            showMessage(getString(R.string.auth_error_generic))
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
                    binding?.emailLayout?.let { it.error = errors.emailError?.let { res -> getString(res) } }
                    binding?.passwordLayout?.let { it.error = errors.passwordError?.let { res -> getString(res) } }
                }
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding?.submitButton?.isEnabled = !isLoading
        binding?.submitButton?.setText(
            if (isLoading) R.string.auth_login_submitting else R.string.auth_login_submit
        )
    }

    private fun showMessage(message: String) {
        val root = binding?.root ?: return
        Snackbar.make(root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun navigateToHome() {
        if (!isAdded) return
        findNavController().navigate(R.id.action_login_to_home)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
