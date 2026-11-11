package com.example.asm_dong.presentation.gamification.achievements

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.asm_dong.R
import com.example.asm_dong.databinding.ItemBadgeBinding
import com.example.asm_dong.domain.model.Badge

/**
 * Renders the two-column badge grid, differentiating unlocked and locked badges.
 */
class BadgeAdapter : ListAdapter<Badge, BadgeAdapter.BadgeViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BadgeViewHolder {
        val binding = ItemBadgeBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BadgeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BadgeViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /** Holder for a single badge card. */
    class BadgeViewHolder(private val binding: ItemBadgeBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(badge: Badge) {
            val context = binding.root.context
            binding.badgeTitle.text = badge.title
            binding.badgeDescription.text = badge.description
            binding.badgeIcon.setImageResource(iconFor(badge.iconName))

            if (badge.unlocked) {
                binding.badgeCard.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.brand_amber_container)
                )
                binding.badgeCard.strokeColor =
                    ContextCompat.getColor(context, R.color.brand_amber_border)
                binding.badgeIconContainer.setBackgroundResource(R.drawable.ic_gami_bg_circle_amber)
                binding.badgeIcon.imageTintList =
                    ContextCompat.getColorStateList(context, R.color.brand_amber_text)
                binding.badgeStateIcon.setImageResource(R.drawable.ic_gami_check_circle)
                binding.badgeStateIcon.imageTintList =
                    ContextCompat.getColorStateList(context, R.color.brand_primary)
                binding.badgeStateIcon.isVisible = true
                binding.badgeXp.isVisible = true
                binding.badgeXp.text = context.getString(R.string.gami_achievements_badge_xp, badge.target * 5)
                binding.badgeStatus.isVisible = true
                binding.badgeStatus.text = context.getString(R.string.gami_achievements_badge_unlocked)
                binding.badgeStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.brand_primary)
                )
                binding.badgeProgressGroup.isVisible = false
            } else {
                binding.badgeCard.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.surface_container_low)
                )
                binding.badgeCard.strokeColor =
                    ContextCompat.getColor(context, R.color.border)
                binding.badgeIconContainer.setBackgroundResource(R.drawable.ic_gami_bg_circle_locked)
                binding.badgeIcon.imageTintList =
                    ContextCompat.getColorStateList(context, R.color.text_tertiary)
                binding.badgeStateIcon.setImageResource(R.drawable.ic_gami_lock)
                binding.badgeStateIcon.imageTintList =
                    ContextCompat.getColorStateList(context, R.color.text_tertiary)
                binding.badgeStateIcon.isVisible = true
                binding.badgeXp.isVisible = false
                binding.badgeStatus.isVisible = false
                binding.badgeProgressGroup.isVisible = true
                binding.badgeProgressText.text = context.getString(
                    R.string.gami_achievements_badge_progress,
                    badge.progress,
                    badge.target
                )
                val percent = if (badge.target > 0) {
                    (badge.progress * 100 / badge.target).coerceIn(0, 100)
                } else {
                    0
                }
                binding.badgeProgress.setProgressCompat(percent, false)
            }
        }

        private fun iconFor(iconName: String): Int = when (iconName) {
            "wb_sunny" -> R.drawable.ic_gami_sun
            "local_fire_department" -> R.drawable.ic_gami_fire
            "functions" -> R.drawable.ic_gami_function
            "bolt" -> R.drawable.ic_gami_bolt
            "verified" -> R.drawable.ic_gami_verified
            "dark_mode" -> R.drawable.ic_gami_moon
            "emoji_events" -> R.drawable.ic_gami_trophy
            "menu_book" -> R.drawable.ic_gami_book
            else -> R.drawable.ic_gami_award
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Badge>() {
            override fun areItemsTheSame(oldItem: Badge, newItem: Badge): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: Badge, newItem: Badge): Boolean =
                oldItem == newItem
        }
    }
}
