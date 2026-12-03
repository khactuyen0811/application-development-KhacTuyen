package com.example.asm_dong.data.mock

import com.example.asm_dong.data.remote.TokenStore
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.UserRepository
import kotlinx.coroutines.delay

/** Mock in-memory user store synchronized with TokenStore session identity. */
class MockUserRepository : UserRepository {

    private var cachedUser: User = MockData.currentUser

    override suspend fun getUser(): User {
        delay(200)
        val name = TokenStore.userName()
        val email = TokenStore.userEmail()
        if (!name.isNullOrBlank() || !email.isNullOrBlank()) {
            cachedUser = cachedUser.copy(
                name = name ?: cachedUser.name,
                email = email ?: cachedUser.email
            )
        }
        return cachedUser
    }

    override suspend fun updateUser(updated: User): User {
        delay(300)
        cachedUser = updated
        TokenStore.updateIdentity(updated.name, updated.email)
        return cachedUser
    }
}
