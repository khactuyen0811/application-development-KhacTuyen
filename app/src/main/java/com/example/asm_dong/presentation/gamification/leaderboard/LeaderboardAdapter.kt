package com.example.asm_dong.presentation.gamification.leaderboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.asm_dong.R
import com.example.asm_dong.databinding.ItemLeaderboardRowBinding
import com.example.asm_dong.domain.model.LeaderboardEntry

/**
 * Renders the ranked rows below the podium, highlighting the current user row.
 */
class LeaderboardAdapter : ListAdapter<LeaderboardEntry, LeaderboardAdapter.RowViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RowViewHolder {
        val binding =
            ItemLeaderboardRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RowViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RowViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /** Holder for a single ranking row. */
    class RowViewHolder(private val binding: ItemLeaderboardRowBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: LeaderboardEntry) {
            val context = binding.root.context
            binding.rowRank.text = entry.rank.toString()
            binding.rowName.text = entry.name
            binding.rowXp.text = context.getString(R.string.gami_leaderboard_xp_format, entry.xp)
            binding.rowYouBadge.isVisible = entry.isCurrentUser

            if (entry.isCurrentUser) {
                binding.rowCard.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.brand_primary_soft)
                )
                binding.rowCard.strokeColor =
                    ContextCompat.getColor(context, R.color.brand_primary)
                binding.rowName.setTextColor(
                    ContextCompat.getColor(context, R.color.brand_primary)
                )
                binding.rowAvatar.imageTintList =
                    ContextCompat.getColorStateList(context, R.color.brand_primary)
            } else {
                binding.rowCard.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.surface_container_lowest)
                )
                binding.rowCard.strokeColor =
                    ContextCompat.getColor(context, R.color.border)
                binding.rowName.setTextColor(
                    ContextCompat.getColor(context, R.color.on_surface)
                )
                binding.rowAvatar.imageTintList =
                    ContextCompat.getColorStateList(context, R.color.text_secondary)
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<LeaderboardEntry>() {
            override fun areItemsTheSame(oldItem: LeaderboardEntry, newItem: LeaderboardEntry): Boolean =
                oldItem.rank == newItem.rank

            override fun areContentsTheSame(oldItem: LeaderboardEntry, newItem: LeaderboardEntry): Boolean =
                oldItem == newItem
        }
    }
}
