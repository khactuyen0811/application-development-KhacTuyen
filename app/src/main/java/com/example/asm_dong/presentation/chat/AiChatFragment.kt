package com.example.asm_dong.presentation.chat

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
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.asm_dong.R
import com.example.asm_dong.databinding.FragmentAiChatBinding
import com.example.asm_dong.domain.model.ChatMessage
import com.example.asm_dong.domain.model.ChatSender
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * AI mentor chat screen. Renders the conversation thread, streams mentor answers
 * and sends the typed question to the chat repository.
 */
class AiChatFragment : Fragment() {

    private var _binding: FragmentAiChatBinding? = null
    private val binding get() = _binding

    private val viewModel: AiChatViewModel by viewModels()

    private var adapter: ChatAdapter? = null

    private var lastMessageCount = 0

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val fragmentBinding = FragmentAiChatBinding.inflate(inflater, container, false)
        _binding = fragmentBinding
        return fragmentBinding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val chatAdapter = ChatAdapter(onSuggestionClicked = ::onSuggestionClicked)
        adapter = chatAdapter
        binding?.recyclerMessages?.layoutManager = LinearLayoutManager(requireContext())
        binding?.recyclerMessages?.adapter = chatAdapter

        binding?.buttonBack?.setOnClickListener { findNavController().navigateUp() }
        binding?.buttonSend?.setOnClickListener { sendCurrentInput() }
        binding?.buttonAttach?.setOnClickListener {
            Snackbar.make(requireView(), R.string.core_chat_attach, Snackbar.LENGTH_SHORT).show()
        }
        binding?.buttonHistory?.setOnClickListener {
            Snackbar.make(requireView(), R.string.core_chat_history, Snackbar.LENGTH_SHORT).show()
        }

        observeState()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.messages.collect { messages ->
                        adapter?.submitList(buildRows(messages))
                        if (messages.size > lastMessageCount) {
                            lastMessageCount = messages.size
                            if (messages.isNotEmpty()) {
                                binding?.recyclerMessages?.smoothScrollToPosition(messages.size - 1)
                            }
                        }
                    }
                }
                launch {
                    viewModel.isThinking.collect { thinking ->
                        binding?.textThinking?.isVisible = thinking
                        binding?.buttonSend?.isEnabled = !thinking
                    }
                }
                launch {
                    viewModel.error.collect { error ->
                        if (!error.isNullOrBlank()) {
                            Snackbar.make(requireView(), error, Snackbar.LENGTH_LONG).show()
                            viewModel.clearError()
                        }
                    }
                }
            }
        }
    }

    private fun buildRows(messages: List<ChatMessage>): List<ChatRow> {
        val rows = mutableListOf<ChatRow>()
        var dividerInserted = false
        messages.forEach { message ->
            if (!dividerInserted) {
                rows.add(ChatRow.DayDivider(key = "divider_${message.id}"))
                dividerInserted = true
            }
            rows.add(
                if (message.sender == ChatSender.USER) {
                    ChatRow.User(message)
                } else {
                    ChatRow.Mentor(message)
                }
            )
        }
        return rows
    }

    private fun onSuggestionClicked(suggestion: String) {
        binding?.editInput?.setText(suggestion)
        binding?.editInput?.setSelection(suggestion.length)
    }

    private fun sendCurrentInput() {
        val text = binding?.editInput?.text?.toString().orEmpty()
        if (text.isBlank()) return
        viewModel.send(text)
        binding?.editInput?.setText("")
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding?.recyclerMessages?.adapter = null
        adapter = null
        _binding = null
    }
}
