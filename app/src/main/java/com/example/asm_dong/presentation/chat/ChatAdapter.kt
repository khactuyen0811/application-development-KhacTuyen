package com.example.asm_dong.presentation.chat

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.asm_dong.R
import com.example.asm_dong.databinding.ItemChatAiCardBinding
import com.example.asm_dong.databinding.ItemChatDayDividerBinding
import com.example.asm_dong.databinding.ItemChatMessageBinding
import com.example.asm_dong.domain.model.ChatMessage

/**
 * A single row of the conversation thread. The thread mixes day dividers,
 * student bubbles and rich mentor cards.
 */
sealed interface ChatRow {
    val key: String

    data class DayDivider(override val key: String) : ChatRow
    data class User(val message: ChatMessage) : ChatRow {
        override val key: String get() = "user_${message.id}"
    }

    data class Mentor(val message: ChatMessage) : ChatRow {
        override val key: String get() = "mentor_${message.id}"
    }
}

/**
 * Renders the conversation thread. Mentor cards expose their step-by-step block
 * as a collapsible section and forward tapped suggestions through [onSuggestionClicked].
 */
class ChatAdapter(
    private val onSuggestionClicked: (String) -> Unit
) : ListAdapter<ChatRow, RecyclerView.ViewHolder>(Diff) {

    override fun getItemViewType(position: Int): Int = when (getItem(position)) {
        is ChatRow.DayDivider -> TYPE_DIVIDER
        is ChatRow.User -> TYPE_USER
        is ChatRow.Mentor -> TYPE_MENTOR
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_DIVIDER -> DividerHolder(ItemChatDayDividerBinding.inflate(inflater, parent, false))
            TYPE_USER -> UserHolder(ItemChatMessageBinding.inflate(inflater, parent, false))
            else -> MentorHolder(ItemChatAiCardBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is ChatRow.DayDivider -> (holder as DividerHolder).bind(row)
            is ChatRow.User -> (holder as UserHolder).bind(row.message)
            is ChatRow.Mentor -> (holder as MentorHolder).bind(row.message)
        }
    }

    private class DividerHolder(private val binding: ItemChatDayDividerBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(@Suppress("UNUSED_PARAMETER") row: ChatRow.DayDivider) {
            binding.textDayDivider.text = binding.root.context.getString(R.string.core_chat_day_divider)
        }
    }

    private class UserHolder(private val binding: ItemChatMessageBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(message: ChatMessage) {
            binding.textMessage.text = message.text
            binding.textTimestamp.text = message.timestamp
        }
    }

    private inner class MentorHolder(private val binding: ItemChatAiCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private var stepsExpanded = true

        fun bind(message: ChatMessage) {
            val context = binding.root.context
            binding.textAiMessage.text = message.text
            binding.textAiTimestamp.text = message.timestamp

            val confidence = message.confidence
            if (confidence != null) {
                binding.textConfidence.visibility = android.view.View.VISIBLE
                binding.textConfidence.text =
                    context.getString(R.string.core_chat_confidence, confidence)
            } else {
                binding.textConfidence.visibility = android.view.View.GONE
            }

            val finalAnswer = message.finalAnswer
            if (finalAnswer.isNullOrBlank()) {
                binding.cardFinalAnswer.visibility = android.view.View.GONE
            } else {
                binding.cardFinalAnswer.visibility = android.view.View.VISIBLE
                binding.textFinalAnswer.text = finalAnswer
            }

            binding.textStepCount.text =
                context.getString(R.string.core_chat_steps_count, message.steps.size)
            bindSteps(message.steps)
            bindSuggestions(message.suggestions)
        }

        private fun bindSteps(steps: List<String>) {
            binding.containerSteps.removeAllViews()
            val context = binding.root.context
            steps.forEachIndexed { index, step ->
                val row = LayoutInflater.from(context)
                    .inflate(R.layout.item_chat_step, binding.containerSteps, false)
                row.findViewById<TextView>(R.id.textStepNumber).text = (index + 1).toString()
                row.findViewById<TextView>(R.id.textStepContent).text = step
                binding.containerSteps.addView(row)
            }
            binding.buttonToggleSteps.setOnClickListener {
                stepsExpanded = !stepsExpanded
                binding.containerSteps.visibility =
                    if (stepsExpanded) android.view.View.VISIBLE else android.view.View.GONE
                binding.iconToggleSteps.setImageResource(
                    if (stepsExpanded) R.drawable.ic_core_expand_less else R.drawable.ic_core_expand_more
                )
            }
        }

        private fun bindSuggestions(suggestions: List<String>) {
            binding.containerSuggestions.removeAllViews()
            if (suggestions.isEmpty()) {
                binding.panelSuggestions.visibility = android.view.View.GONE
                return
            }
            binding.panelSuggestions.visibility = android.view.View.VISIBLE
            val context = binding.root.context
            suggestions.forEach { suggestion ->
                val pill = TextView(context)
                pill.text = context.getString(R.string.core_chat_suggestion_format, suggestion)
                pill.setBackgroundResource(R.drawable.ic_core_suggestion_pill)
                pill.setTextColor(context.getColor(R.color.brand_primary))
                pill.textSize = 14f
                val padding = context.resources.getDimensionPixelSize(R.dimen.space_md)
                pill.setPadding(padding, padding / 2, padding, padding / 2)
                pill.setOnClickListener { onSuggestionClicked(suggestion) }
                binding.containerSuggestions.addView(pill)
            }
        }
    }

    private object Diff : DiffUtil.ItemCallback<ChatRow>() {
        override fun areItemsTheSame(oldItem: ChatRow, newItem: ChatRow): Boolean =
            oldItem.key == newItem.key

        override fun areContentsTheSame(oldItem: ChatRow, newItem: ChatRow): Boolean =
            oldItem == newItem
    }

    private companion object {
        const val TYPE_DIVIDER = 0
        const val TYPE_USER = 1
        const val TYPE_MENTOR = 2
    }
}
