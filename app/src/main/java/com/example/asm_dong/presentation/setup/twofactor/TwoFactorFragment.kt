package com.example.asm_dong.presentation.setup.twofactor

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentOtpBinding
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.launch

/**
 * Two-factor authentication screen: the student enters the 6-digit OTP that was
 * sent to their email. On success the user is forwarded to the personalization flow.
 */
class TwoFactorFragment : Fragment() {

    private var _binding: FragmentOtpBinding? = null

    private val viewModel: TwoFactorViewModel by viewModels()

    private var isUpdatingFields = false

    private var otpFields: List<EditText> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentOtpBinding.inflate(inflater, container, false)
        _binding = binding
        otpFields = listOf(
            binding.otp1,
            binding.otp2,
            binding.otp3,
            binding.otp4,
            binding.otp5,
            binding.otp6
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupToolbar()
        setupOtpInputs()
        setupActions()
        observeState()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        otpFields = emptyList()
        _binding = null
    }

    private fun setupToolbar() {
        _binding?.btnBack?.setOnClickListener {
            findNavController().navigateUp()
        }
    }

    private fun setupActions() {
        _binding?.btnVerify?.setOnClickListener {
            hideKeyboard()
            viewModel.verifyCode(
                incompleteMessage = getString(R.string.setup_2fa_error_incomplete),
                genericMessage = getString(R.string.setup_2fa_error_generic)
            )
        }
        _binding?.btnResend?.setOnClickListener {
            viewModel.resendCode()
        }
    }

    private fun setupOtpInputs() {
        otpFields.forEachIndexed { index, field ->
            field.addTextChangedListener(object : TextWatcher {
                private var insertedCount = 0

                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit

                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    insertedCount = count
                }

                override fun afterTextChanged(s: Editable?) {
                    if (isUpdatingFields) return
                    val text = s?.toString().orEmpty()
                    handleInput(index, field, text, insertedCount > 1)
                }
            })

            field.setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_DEL && event.action == KeyEvent.ACTION_DOWN) {
                    if (field.text.isNullOrEmpty()) {
                        val previous = otpFields.getOrNull(index - 1)
                        previous?.let {
                            isUpdatingFields = true
                            it.setText("")
                            isUpdatingFields = false
                            it.requestFocus()
                        }
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            }
        }

        otpFields.firstOrNull()?.requestFocus()
    }

    /**
     * Handles a single digit entry, a paste of the whole code and deletion of the
     * previous digit. Keeps the six boxes in sync and pushes the code to the ViewModel.
     */
    private fun handleInput(
        index: Int,
        field: EditText,
        text: String,
        isPaste: Boolean
    ) {
        if (isPaste) {
            handlePaste(text)
            return
        }

        if (text.isEmpty()) {
            // A digit was removed: step back to the previous box.
            otpFields.getOrNull(index - 1)?.requestFocus()
            syncCode()
            return
        }

        if (text.length > 1) {
            // More than one character typed at once (e.g. IME suggestion): keep the last one.
            field.setText(text.takeLast(1))
            return
        }

        val next = otpFields.getOrNull(index + 1)
        if (next != null) {
            next.requestFocus()
        }

        syncCode()
    }

    private fun handlePaste(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(TwoFactorViewModel.OTP_LENGTH)
        if (digits.isEmpty()) return

        isUpdatingFields = true
        otpFields.forEach { it.setText("") }
        digits.forEachIndexed { offset, digit ->
            val field = otpFields.getOrNull(offset) ?: return@forEachIndexed
            field.setText(digit.toString())
        }
        isUpdatingFields = false

        otpFields.getOrNull((digits.length - 1).coerceAtLeast(0))?.requestFocus()
        syncCode()
    }

    private fun syncCode() {
        val code = otpFields.joinToString("") { it.text?.toString().orEmpty() }
        viewModel.updateCode(code)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.verifyState.collect { state ->
                        renderVerifyState(state)
                    }
                }
                launch {
                    viewModel.secondsLeft.collect { seconds ->
                        renderCountdown(seconds)
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            TwoFactorEvent.Verified -> {
                                val action = if (isRegisterFlow()) {
                                    R.id.action_twoFactor_to_personalizationEducation
                                } else {
                                    R.id.action_twoFactor_to_home
                                }
                                findNavController().navigate(action)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun isRegisterFlow(): Boolean =
        arguments?.getString(TwoFactorAuthMode.ARG) == TwoFactorAuthMode.REGISTER

    private fun renderVerifyState(state: UiState<Unit>) {
        val current = _binding ?: return
        val loading = state is UiState.Loading
        current.progressVerify.isVisible = loading
        current.btnVerify.isEnabled = !loading
        current.btnVerify.setText(
            if (loading) R.string.setup_2fa_verifying else R.string.setup_2fa_verify
        )

        when (state) {
            is UiState.Error -> {
                current.tvError.isVisible = true
                current.tvError.text = state.message
            }
            else -> current.tvError.isVisible = false
        }
    }

    private fun renderCountdown(seconds: Int) {
        val current = _binding ?: return
        if (seconds > 0) {
            current.tvResendCountdown.isVisible = true
            current.tvResendCountdown.text = getString(
                R.string.setup_2fa_resend_countdown,
                seconds / 60,
                seconds % 60
            )
            current.btnResend.isVisible = false
        } else {
            current.tvResendCountdown.isVisible = false
            current.btnResend.isVisible = true
        }
    }

    private fun hideKeyboard() {
        val current = _binding ?: return
        val manager = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        manager?.hideSoftInputFromWindow(current.root.windowToken, 0)
    }
}

/** Navigation argument used to distinguish the login and registration OTP flows. */
object TwoFactorAuthMode {
    const val ARG = "authMode"
    const val LOGIN = "login"
    const val REGISTER = "register"
}
