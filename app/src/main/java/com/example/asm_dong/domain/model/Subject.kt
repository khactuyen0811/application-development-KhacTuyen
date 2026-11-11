package com.example.asm_dong.domain.model

/**
 * A study subject. [iconName] is the Material Symbol name from the design; map it
 * to a drawable inside the feature module that renders it.
 */
data class Subject(
    val id: String,
    val name: String,
    val iconName: String,
    val questionCount: Int
)
