package com.example.asm_dong.data.remote.auth

import com.google.gson.JsonElement

/** Profile payload returned by the auth and user endpoints. */
data class UserDto(
    val id: String = "",
    val email: String = "",
    val name: String = "",
    val avatar: String? = null,
    val educationLevel: String? = null,
    val subjects: List<String> = emptyList(),
    val explanationStyle: String? = null,
    val xp: Int = 0,
    val level: Int = 1,
    val badges: List<JsonElement> = emptyList(),
    val theme: String = "default",
    val streak: Int = 0
)

/** Authentication payload containing the JWT and the signed-in user. */
data class AuthResponse(
    val token: String = "",
    val user: UserDto = UserDto()
)

/** Body of `POST auth/register`. */
data class RegisterRequest(
    val email: String,
    val password: String,
    val name: String,
    val educationLevel: String? = null,
    val subjects: List<String>? = null,
    val explanationStyle: String? = null
)

/** Body of `POST auth/login`. */
data class LoginRequest(
    val email: String,
    val password: String
)

/** Body of `POST auth/2fa/verify`. */
data class TwoFactorVerifyRequest(
    val code: String
)

/** Payload of `POST auth/refresh`. */
data class TokenResponse(
    val token: String = ""
)

/** Generic status payload used by logout, 2FA and password mutations. */
data class StatusResponse(
    val loggedOut: Boolean? = null,
    val updated: Boolean? = null,
    val twoFactorEnabled: Boolean? = null
)
