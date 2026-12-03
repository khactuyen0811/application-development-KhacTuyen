package com.example.asm_dong.data.local

import android.content.Context
import com.example.asm_dong.data.remote.ApiClient
import com.google.gson.reflect.TypeToken
import java.io.File

/**
 * Local JSON file storage for registered users (`registered_users.json`).
 */
object LocalUserStorage {
    private const val FILE_NAME = "registered_users.json"
    private lateinit var file: File

    fun init(context: Context) {
        file = File(context.applicationContext.filesDir, FILE_NAME)
    }

    fun saveUsers(users: List<RegisteredUser>) {
        runCatching {
            val json = ApiClient.gson.toJson(users)
            file.writeText(json)
        }
    }

    fun loadUsers(): MutableList<RegisteredUser> {
        return runCatching {
            if (!file.exists()) return mutableListOf()
            val json = file.readText()
            val type = object : TypeToken<MutableList<RegisteredUser>>() {}.type
            ApiClient.gson.fromJson<MutableList<RegisteredUser>>(json, type) ?: mutableListOf()
        }.getOrNull() ?: mutableListOf()
    }
}

data class RegisteredUser(
    val email: String,
    val name: String,
    val password: String
)
