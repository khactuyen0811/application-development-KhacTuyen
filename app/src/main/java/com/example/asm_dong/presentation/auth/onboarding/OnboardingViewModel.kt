package com.example.asm_dong.presentation.auth.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.example.asm_dong.R
import com.example.asm_dong.presentation.common.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel holding the onboarding carousel content and the currently visible
 * slide index.
 */
class OnboardingViewModel : ViewModel() {

    private val _state = MutableStateFlow<UiState<OnboardingState>>(UiState.Success(OnboardingState(slides, 0)))
    private val _currentPage = MutableStateFlow(0)

    /** Carousel content plus the current page index. */
    val state: StateFlow<UiState<OnboardingState>> = _state.asStateFlow()

    /** Index of the slide currently displayed. */
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    /**
     * Stores the new page index and refreshes the exposed state.
     *
     * @param page index of the newly selected slide.
     */
    fun onPageSelected(page: Int) {
        _currentPage.value = page
        _state.value = UiState.Success(OnboardingState(slides, page))
    }

    /** True when the user is on the last slide. */
    fun isLastPage(): Boolean = _currentPage.value == slides.lastIndex

    companion object {
        /** Static mock content for the three onboarding slides. */
        val slides = listOf(
            OnboardingSlide(
                titleRes = R.string.auth_slide_1_title,
                bodyRes = R.string.auth_slide_1_body,
                iconRes = R.drawable.ic_auth_photo_camera
            ),
            OnboardingSlide(
                titleRes = R.string.auth_slide_2_title,
                bodyRes = R.string.auth_slide_2_body,
                iconRes = R.drawable.ic_auth_checklist
            ),
            OnboardingSlide(
                titleRes = R.string.auth_slide_3_title,
                bodyRes = R.string.auth_slide_3_body,
                iconRes = R.drawable.ic_auth_fire
            )
        )
    }
}

/**
 * State of the onboarding carousel.
 *
 * @property slides list of slides to render.
 * @property currentPage index of the visible slide.
 */
data class OnboardingState(
    val slides: List<OnboardingSlide>,
    val currentPage: Int
)

/**
 * A single onboarding slide.
 *
 * @property titleRes headline of the slide.
 * @property bodyRes supporting description.
 * @property iconRes illustration icon.
 */
data class OnboardingSlide(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    @DrawableRes val iconRes: Int
)
