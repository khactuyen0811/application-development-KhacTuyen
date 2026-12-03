package com.example.asm_dong.presentation.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentCameraScannerBinding
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Simulated camera scanner. The HUD offers a subject picker, grid and flash
 * toggles and a shutter button that opens the scan solution preview.
 */
class CameraScannerFragment : Fragment() {

    private var _binding: FragmentCameraScannerBinding? = null
    private val binding get() = _binding

    private val viewModel: CameraScannerViewModel by viewModels()

    private var subjectSheet: BottomSheetDialog? = null
    private var hasNavigated = false

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            view?.let {
                Snackbar.make(it, R.string.core_scanner_permission_denied, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentCameraScannerBinding.inflate(inflater, container, false)
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hasNavigated = false

        binding?.buttonClose?.setOnClickListener { findNavController().navigateUp() }
        binding?.buttonGrid?.setOnClickListener { viewModel.toggleGrid() }
        binding?.buttonFlash?.setOnClickListener { viewModel.toggleFlash() }
        binding?.buttonSubject?.setOnClickListener { showSubjectSheet() }
        binding?.buttonShutter?.setOnClickListener { capture() }
        binding?.buttonGallery?.setOnClickListener {
            Snackbar.make(requireView(), R.string.core_scanner_gallery_action, Snackbar.LENGTH_SHORT)
                .show()
        }
        binding?.buttonManual?.setOnClickListener {
            Snackbar.make(requireView(), R.string.core_scanner_manual_action, Snackbar.LENGTH_SHORT)
                .show()
        }
        binding?.modeSingle?.setOnClickListener { viewModel.selectMode(ScanMode.SINGLE) }
        binding?.modeMulti?.setOnClickListener { viewModel.selectMode(ScanMode.MULTI) }
        binding?.modePage?.setOnClickListener { viewModel.selectMode(ScanMode.PAGE) }

        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        observeState()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state -> render(state) }
            }
        }
    }

    private fun render(state: ScannerUiState) {
        val currentBinding = binding ?: return

        currentBinding.textSubject.setText(state.subject.labelRes)
        currentBinding.gridOverlay.isVisible = state.gridVisible
        currentBinding.buttonFlash.setImageResource(
            if (state.flashEnabled) R.drawable.ic_core_flash_on else R.drawable.ic_core_flash_off
        )
        currentBinding.pillAnalyzing.isVisible = state.analyzing
        currentBinding.textAnalyzing.setText(
            if (state.analyzing) R.string.core_scanner_analyzing else R.string.core_scanner_ready
        )

        val activeColor = ContextCompat.getColor(requireContext(), R.color.primary_container)
        val inactiveColor = ContextCompat.getColor(requireContext(), R.color.inverse_surface)
        val activeText = ContextCompat.getColor(requireContext(), R.color.on_primary)
        val inactiveText = ContextCompat.getColor(requireContext(), R.color.inverse_on_surface)

        listOf(
            currentBinding.modeSingle to (state.mode == ScanMode.SINGLE),
            currentBinding.modeMulti to (state.mode == ScanMode.MULTI),
            currentBinding.modePage to (state.mode == ScanMode.PAGE)
        ).forEach { (view, selected) ->
            view.setBackgroundColor(if (selected) activeColor else inactiveColor)
            view.setTextColor(if (selected) activeText else inactiveText)
        }
    }

    private fun showSubjectSheet() {
        val dialog = BottomSheetDialog(requireContext())
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(0, resources.getDimensionPixelSize(R.dimen.space_sm), 0, 0)
        }

        ScanSubject.values().forEach { subject ->
            val textView = TextView(requireContext()).apply {
                text = getString(subject.labelRes)
                textSize = 16f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                val padding = resources.getDimensionPixelSize(R.dimen.space_md)
                setPadding(padding * 2, padding, padding * 2, padding)
                setOnClickListener {
                    viewModel.selectSubject(subject)
                    dialog.dismiss()
                }
            }
            container.addView(textView)
        }

        dialog.setContentView(container)
        subjectSheet = dialog
        dialog.show()
    }

    private fun capture() {
        if (!isAdded || hasNavigated) return
        hasNavigated = true
        viewModel.startAnalysis()
        findNavController().navigate(R.id.action_cameraScanner_to_scanPreview)
    }

    override fun onDestroyView() {
        subjectSheet?.dismiss()
        subjectSheet = null
        super.onDestroyView()
        _binding = null
    }
}
