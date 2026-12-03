package com.example.asm_dong.data.mock

import com.example.asm_dong.data.local.LocalUserStorage
import com.example.asm_dong.data.local.RegisteredUser
import com.example.asm_dong.data.remote.TokenStore
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.AuthRepository
import kotlinx.coroutines.delay

/** Mock auth source with local JSON user persistence. */
class MockAuthRepository : AuthRepository {

    override suspend fun register(name: String, email: String, password: String): Result<User> {
        delay(800)
        return if (email.isNotBlank() && password.length >= 4) {
            val users = LocalUserStorage.loadUsers()
            if (users.none { it.email.equals(email, ignoreCase = true) }) {
                users.add(RegisteredUser(email, name.ifBlank { email }, password))
                LocalUserStorage.saveUsers(users)
            }
            TokenStore.saveSession("mock-token", MockData.currentUser.id, name.ifBlank { email }, email)
            Result.success(MockData.currentUser.copy(name = name.ifBlank { email }, email = email))
        } else {
            Result.failure(IllegalArgumentException("Invalid registration details"))
        }
    }

    override suspend fun login(email: String, password: String): Result<User> {
        delay(800)
        return if (email.isNotBlank() && password.length >= 4) {
            val users = LocalUserStorage.loadUsers()
            val found = users.find { it.email.equals(email, ignoreCase = true) }
            val userName = found?.name ?: email
            TokenStore.saveSession("mock-token", MockData.currentUser.id, userName, email)
            Result.success(MockData.currentUser.copy(name = userName, email = email))
        } else {
            Result.failure(IllegalArgumentException("Email or password is incorrect"))
        }
    }

    override suspend fun verifyOtp(code: String): Result<Unit> {
        delay(600)
        return Result.success(Unit)
    }

    override suspend fun logout() {
        delay(300)
        TokenStore.clear()
    }
}
