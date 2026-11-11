package com.example.asm_dong.data.mock

import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.AuthRepository
import kotlinx.coroutines.delay

/** Mock auth source. Any non-empty OTP (6 digits) is accepted. */
class MockAuthRepository : AuthRepository {

    override suspend fun register(name: String, email: String, password: String): Result<User> {
        delay(800)
        return if (email.isNotBlank() && password.length >= 8) {
            Result.success(MockData.currentUser)
        } else {
            Result.failure(IllegalArgumentException("Invalid registration details"))
        }
    }

    override suspend fun login(email: String, password: String): Result<User> {
        delay(800)
        return if (email.isNotBlank() && password.length >= 8) {
            Result.success(MockData.currentUser)
        } else {
            Result.failure(IllegalArgumentException("Email or password is incorrect"))
        }
    }

    override suspend fun verifyOtp(code: String): Result<Unit> {
        delay(600)
        return if (code.length == 6) Result.success(Unit) else Result.failure(IllegalArgumentException("Invalid OTP"))
    }

    override suspend fun logout() {
        delay(300)
    }
}
