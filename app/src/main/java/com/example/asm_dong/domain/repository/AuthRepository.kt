package com.example.asm_dong.domain.repository

import com.example.asm_dong.domain.model.User

/** Handles authentication flows. Backed by a mock implementation for now. */
interface AuthRepository {
    suspend fun register(name: String, email: String, password: String): Result<User>
    suspend fun login(email: String, password: String): Result<User>
    suspend fun verifyOtp(code: String): Result<Unit>
    suspend fun logout()
}
