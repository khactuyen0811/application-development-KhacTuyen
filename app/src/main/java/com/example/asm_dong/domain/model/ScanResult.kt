package com.example.asm_dong.domain.model

data class ScanResult(
    val id: String,
    val subjectName: String,
    val ocrText: String,
    val finalAnswer: String,
    val steps: List<String>,
    val commentary: String,
    val confidencePercent: Int
)
