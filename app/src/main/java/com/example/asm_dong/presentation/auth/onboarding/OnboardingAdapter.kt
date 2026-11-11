package com.example.asm_dong.presentation.auth.onboarding

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.asm_dong.databinding.ItemOnboardingSlideBinding

/**
 * Adapter rendering the onboarding slides inside a [androidx.viewpager2.widget.ViewPager2].
 */
class OnboardingAdapter(
    private val slides: List<OnboardingSlide>
) : RecyclerView.Adapter<OnboardingAdapter.SlideViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SlideViewHolder {
        val binding = ItemOnboardingSlideBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return SlideViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SlideViewHolder, position: Int) {
        holder.bind(slides[position])
    }

    override fun getItemCount(): Int = slides.size

    /**
     * ViewHolder holding the views of a single onboarding slide.
     *
     * @param binding generated binding for `item_onboarding_slide.xml`.
     */
    class SlideViewHolder(
        private val binding: ItemOnboardingSlideBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(slide: OnboardingSlide) {
            binding.titleText.setText(slide.titleRes)
            binding.bodyText.setText(slide.bodyRes)
            binding.illustrationIcon.setImageResource(slide.iconRes)
        }
    }
}
