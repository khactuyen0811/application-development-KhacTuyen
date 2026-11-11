package com.example.asm_dong.domain.repository

import com.example.asm_dong.domain.model.User

/** Current user profile access. */
interface UserRepository {
    suspend fun getUser(): User
    suspend fun updateUser(user: User): User
}
