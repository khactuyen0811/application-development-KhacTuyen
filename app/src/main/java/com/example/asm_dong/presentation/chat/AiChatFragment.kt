package com.example.asm_dong.presentation.chat

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.GravityCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.asm_dong.R
import com.example.asm_dong.data.local.ChatSession
import com.example.asm_dong.data.mock.MockChatRepository
import com.example.asm_dong.databinding.FragmentAiChatBinding
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.ChatMessage
import com.example.asm_dong.domain.model.ChatSender
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * AI mentor chat screen with a sidebar drawer for chat history sessions.
 */
class AiChatFragment : Fragment() {

    private var _binding: FragmentAiChatBinding? = null
    private val binding get() = _binding

    private val viewModel: AiChatViewModel by viewModels()

    private var adapter: ChatAdapter? = null
    private var sessionAdapter: ChatSessionAdapter? = null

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

        // Setup sidebar session adapter
        val sessAdapter = ChatSessionAdapter(onSessionClicked = ::onSessionClicked)
        sessionAdapter = sessAdapter
        binding?.recyclerSessions?.layoutManager = LinearLayoutManager(requireContext())
        binding?.recyclerSessions?.adapter = sessAdapter

        binding?.buttonBack?.setOnClickListener { findNavController().navigateUp() }
        binding?.buttonSend?.setOnClickListener { sendCurrentInput() }
        binding?.buttonAttach?.setOnClickListener {
            Snackbar.make(requireView(), R.string.core_chat_attach, Snackbar.LENGTH_SHORT).show()
        }
        binding?.buttonHistory?.setOnClickListener {
            toggleSidebar()
        }
        binding?.buttonNewChatSidebar?.setOnClickListener {
            createNewChatSession()
        }

        refreshSessionsList()
        observeState()
    }

    private fun toggleSidebar() {
        val drawer = binding?.drawerLayout ?: return
        if (drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START)
        } else {
            refreshSessionsList()
            drawer.openDrawer(GravityCompat.START)
        }
    }

    private fun refreshSessionsList() {
        val repo = ServiceLocator.chatRepository as? MockChatRepository ?: return
        sessionAdapter?.submitList(repo.getSessions())
    }

    private fun onSessionClicked(session: ChatSession) {
        val repo = ServiceLocator.chatRepository as? MockChatRepository ?: return
        repo.switchSession(session.id)
        viewModel.loadMessages()
        binding?.drawerLayout?.closeDrawer(GravityCompat.START)
        Snackbar.make(requireView(), "Switched to: ${session.title}", Snackbar.LENGTH_SHORT).show()
    }

    private fun createNewChatSession() {
        val repo = ServiceLocator.chatRepository as? MockChatRepository ?: return
        val sessionsCount = repo.getSessions().size
        repo.createNewSession("Study Session #${sessionsCount + 1}")
        viewModel.loadMessages()
        refreshSessionsList()
        binding?.drawerLayout?.closeDrawer(GravityCompat.START)
        Snackbar.make(requireView(), "Started new chat session", Snackbar.LENGTH_SHORT).show()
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
        refreshSessionsList()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding?.recyclerMessages?.adapter = null
        _binding?.recyclerSessions?.adapter = null
        adapter = null
        sessionAdapter = null
        _binding = null
    }
}
