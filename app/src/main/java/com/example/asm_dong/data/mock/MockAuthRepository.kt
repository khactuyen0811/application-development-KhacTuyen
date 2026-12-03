package com.example.asm_dong.data.mock

import com.example.asm_dong.data.local.LocalUserStorage
import com.example.asm_dong.data.local.RegisteredUser
import com.example.asm_dong.data.remote.TokenStore
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.AuthRepository
import kotlinx.coroutines.delay

/** Mock auth source with dynamic session storage and proper name updates on registration. */
class MockAuthRepository : AuthRepository {

    override suspend fun register(name: String, email: String, password: String): Result<User> {
        delay(400)
        val cleanEmail = email.ifBlank { "student@example.com" }
        val cleanName = name.ifBlank { cleanEmail.substringBefore("@") }
        val users = LocalUserStorage.loadUsers()
        
        // Remove existing record for this email so the new name takes effect immediately
        users.removeAll { it.email.equals(cleanEmail, ignoreCase = true) }
        users.add(RegisteredUser(cleanEmail, cleanName, password))
        LocalUserStorage.saveUsers(users)

        TokenStore.saveSession("mock-token", "user_${System.currentTimeMillis()}", cleanName, cleanEmail)
        return Result.success(MockData.currentUser.copy(name = cleanName, email = cleanEmail))
    }

    override suspend fun login(email: String, password: String): Result<User> {
        delay(400)
        val cleanEmail = email.ifBlank { "student@example.com" }
        val users = LocalUserStorage.loadUsers()
        val found = users.find { it.email.equals(cleanEmail, ignoreCase = true) }
        val userName = found?.name ?: cleanEmail.substringBefore("@")

        TokenStore.saveSession("mock-token", "user_${System.currentTimeMillis()}", userName, cleanEmail)
        return Result.success(MockData.currentUser.copy(name = userName, email = cleanEmail))
    }

    override suspend fun verifyOtp(code: String): Result<Unit> {
        delay(300)
        return Result.success(Unit)
    }

    override suspend fun logout() {
        delay(200)
        TokenStore.clear()
    }
}
