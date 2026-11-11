package com.example.asm_dong.data.mock

import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.UserRepository
import kotlinx.coroutines.delay

/** Mock in-memory user store. */
class MockUserRepository : UserRepository {

    private var user: User = MockData.currentUser

    override suspend fun getUser(): User {
        delay(300)
        return user
    }

    override suspend fun updateUser(updated: User): User {
        delay(500)
        user = updated
        return user
    }
}
