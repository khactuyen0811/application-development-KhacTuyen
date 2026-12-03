package com.example.asm_dong.presentation.setup.personalization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asm_dong.data.catalog.SubjectCatalog
import com.example.asm_dong.data.remote.TokenStore
import com.example.asm_dong.di.ServiceLocator
import com.example.asm_dong.domain.model.EducationLevel
import com.example.asm_dong.domain.model.ExplanationStyle
import com.example.asm_dong.domain.model.Subject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Shared ViewModel for the three personalization steps (education level, target
 * subjects and explanation style).
 *
 * It is scoped to the activity so that the selections survive the navigation
 * between the individual step fragments.
 */
class PersonalizationViewModel : ViewModel() {

    private val _educationLevel = MutableStateFlow<EducationLevel?>(null)
    val educationLevel: StateFlow<EducationLevel?> = _educationLevel.asStateFlow()

    private val _selectedSubjects = MutableStateFlow<List<Subject>>(emptyList())
    val selectedSubjects: StateFlow<List<Subject>> = _selectedSubjects.asStateFlow()

    private val _explanationStyle = MutableStateFlow<ExplanationStyle?>(null)
    val explanationStyle: StateFlow<ExplanationStyle?> = _explanationStyle.asStateFlow()

    /** All subjects the student can pick as a target. */
    val availableSubjects: List<Subject> = SubjectCatalog.subjects

    /** Selects a single education level, replacing any previous choice. */
    fun selectEducationLevel(level: EducationLevel) {
        _educationLevel.value = level
    }

    /** Toggles a subject in the multi-select list of target subjects. */
    fun toggleSubject(subject: Subject) {
        val current = _selectedSubjects.value
        _selectedSubjects.value = if (current.any { it.id == subject.id }) {
            current.filterNot { it.id == subject.id }
        } else {
            current + subject
        }
    }

    /** Selects a single explanation style, replacing any previous choice. */
    fun selectExplanationStyle(style: ExplanationStyle) {
        _explanationStyle.value = style
    }

    /** Persists the current selections and always invokes [onComplete]. */
    fun savePersonalization(onComplete: () -> Unit) {
        viewModelScope.launch {
            val level = _educationLevel.value
            val style = _explanationStyle.value
            if (level == null || style == null || !TokenStore.isLoggedIn()) {
                onComplete()
                return@launch
            }
            val subjects = _selectedSubjects.value.map { it.name }
            runCatching {
                val current = ServiceLocator.userRepository.getUser()
                ServiceLocator.userRepository.updateUser(
                    current.copy(
                        educationLevel = level,
                        subjects = subjects,
                        explanationStyle = style
                    )
                )
            }
            onComplete()
        }
    }
}
