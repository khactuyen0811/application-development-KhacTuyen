package com.example.asm_dong.presentation.practice.taking

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.asm_dong.R
import com.example.asm_dong.databinding.ItemQuizOptionBinding

/**
 * Adapter rendering the multiple-choice options of the current question.
 *
 * The selected option is highlighted with the brand primary surface and a
 * check icon; the callback notifies the fragment when the learner picks one.
 */
class QuizOptionAdapter(
    private val onOptionSelected: (Int) -> Unit
) : RecyclerView.Adapter<QuizOptionAdapter.OptionViewHolder>() {

    private var options: List<String> = emptyList()
    private var selectedIndex: Int? = null

    /**
     * Replaces the rendered options and the current selection.
     */
    fun submit(newOptions: List<String>, selected: Int?) {
        options = newOptions
        selectedIndex = selected
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OptionViewHolder {
        val binding = ItemQuizOptionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return OptionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OptionViewHolder, position: Int) {
        holder.bind(options[position], position, selectedIndex == position)
    }

    override fun getItemCount(): Int = options.size

    inner class OptionViewHolder(
        private val binding: ItemQuizOptionBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(text: String, position: Int, isSelected: Boolean) {
            val context = binding.root.context

            binding.optionText.text = text
            binding.optionLetter.text = ('A'.code + position).toChar().toString()

            binding.optionCard.setCardBackgroundColor(
                ContextCompat.getColor(
                    context,
                    if (isSelected) R.color.brand_primary_soft else R.color.surface_container_lowest
                )
            )
            binding.optionCard.setStrokeColor(
                ContextCompat.getColor(
                    context,
                    if (isSelected) R.color.brand_primary else R.color.border
                )
            )

            binding.optionLetter.setBackgroundResource(R.drawable.bg_dot_inactive)
            binding.optionLetter.backgroundTintList = ContextCompat.getColorStateList(
                context,
                if (isSelected) R.color.brand_primary else R.color.surface_container_high
            )
            binding.optionLetter.setTextColor(
                ContextCompat.getColor(
                    context,
                    if (isSelected) R.color.on_primary else R.color.text_secondary
                )
            )

            binding.optionCheck.visibility = if (isSelected) android.view.View.VISIBLE else android.view.View.GONE
            binding.optionState.visibility =
                if (isSelected) android.view.View.VISIBLE else android.view.View.GONE

            binding.root.setOnClickListener { onOptionSelected(position) }
        }
    }
}
