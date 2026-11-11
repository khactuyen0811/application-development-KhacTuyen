package com.example.asm_dong.data.mock

import com.example.asm_dong.domain.model.DashboardStats
import com.example.asm_dong.domain.model.ProgressStats
import com.example.asm_dong.domain.repository.ProgressRepository
import kotlinx.coroutines.delay

/** Mock learning statistics. */
class MockProgressRepository : ProgressRepository {

    override suspend fun getDashboardStats(): DashboardStats {
        delay(300)
        return MockData.dashboardStats
    }

    override suspend fun getProgressStats(): ProgressStats {
        delay(300)
        return MockData.progressStats
    }
}
