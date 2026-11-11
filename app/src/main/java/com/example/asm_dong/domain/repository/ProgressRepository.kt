package com.example.asm_dong.domain.repository

import com.example.asm_dong.domain.model.DashboardStats
import com.example.asm_dong.domain.model.ProgressStats

/** Learning statistics for the home dashboard and analytics screen. */
interface ProgressRepository {
    suspend fun getDashboardStats(): DashboardStats
    suspend fun getProgressStats(): ProgressStats
}
