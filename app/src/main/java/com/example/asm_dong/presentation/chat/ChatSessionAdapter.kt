package com.example.asm_dong.presentation.chat

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.asm_dong.data.local.ChatSession
import com.example.asm_dong.databinding.ItemChatSessionBinding

class ChatSessionAdapter(
    private val onSessionClicked: (ChatSession) -> Unit
) : ListAdapter<ChatSession, ChatSessionAdapter.SessionViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val binding = ItemChatSessionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SessionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SessionViewHolder(private val binding: ItemChatSessionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(session: ChatSession) {
            binding.textSessionTitle.text = session.title
            binding.root.setOnClickListener { onSessionClicked(session) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<ChatSession>() {
        override fun areItemsTheSame(oldItem: ChatSession, newItem: ChatSession): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: ChatSession, newItem: ChatSession): Boolean =
            oldItem == newItem
    }
}
