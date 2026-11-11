package com.example.asm_dong.presentation.practice.result

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.asm_dong.R
import com.example.asm_dong.databinding.ItemQuizBreakdownBinding
import com.example.asm_dong.domain.model.QuestionFeedback

/**
 * Adapter listing the per-question feedback of a finished quiz.
 *
 * Correct answers use the success palette while wrong ones use the danger
 * palette, and the explanation coming from the AI mentor is always displayed.
 */
class QuizBreakdownAdapter : RecyclerView.Adapter<QuizBreakdownAdapter.BreakdownViewHolder>() {

    private var items: List<QuestionFeedback> = emptyList()

    /**
     * Replaces the rendered breakdown entries.
     */
    fun submit(newItems: List<QuestionFeedback>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BreakdownViewHolder {
        val binding = ItemQuizBreakdownBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BreakdownViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BreakdownViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class BreakdownViewHolder(
        private val binding: ItemQuizBreakdownBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(feedback: QuestionFeedback) {
            val context = binding.root.context
            val accent = if (feedback.isCorrect) R.color.success else R.color.danger
            val accentSoft = if (feedback.isCorrect) R.color.success_soft else R.color.danger_soft

            binding.breakdownCard.setCardBackgroundColor(
                ContextCompat.getColor(
                    context,
                    if (feedback.isCorrect) R.color.surface_container_lowest else R.color.danger_soft
                )
            )
            binding.breakdownCard.setStrokeColor(ContextCompat.getColor(context, R.color.border))

            binding.itemIcon.setImageResource(
                if (feedback.isCorrect) R.drawable.ic_practice_check_circle else R.drawable.ic_practice_cancel
            )
            binding.itemIcon.backgroundTintList =
                ContextCompat.getColorStateList(context, accentSoft)
            binding.itemIcon.imageTintList = ContextCompat.getColorStateList(context, accent)

            binding.itemQuestion.text = context.getString(
                R.string.practice_result_question_label,
                feedback.index + 1
            )

            binding.itemAnswers.text = context.getString(
                R.string.practice_result_your_answer,
                feedback.userAnswer
            ) + "  •  " + context.getString(
                R.string.practice_result_correct_answer,
                feedback.correctAnswer
            )

            binding.itemAnswers.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))

            binding.itemExplanation.text = feedback.explanation
            binding.itemExplanation.setTextColor(
                ContextCompat.getColor(context, R.color.text_secondary)
            )
        }
    }
}
