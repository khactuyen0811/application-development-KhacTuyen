package com.example.asm_dong.data.remote.user

import com.example.asm_dong.data.remote.ApiEnvelope
import com.example.asm_dong.data.remote.auth.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

/** Retrofit contract for the current user profile endpoints. */
interface UserApi {

    /** Fetches the authenticated user's profile. */
    @GET("user/me")
    suspend fun getMe(): ApiEnvelope<UserDto>

    /** Updates the authenticated user's editable profile fields. */
    @PUT("user/me")
    suspend fun updateMe(@Body request: UpdateUserRequest): ApiEnvelope<UserDto>
}

/** Editable profile fields sent to `PUT user/me`. */
data class UpdateUserRequest(
    val name: String? = null,
    val educationLevel: String? = null,
    val subjects: List<String>? = null,
    val explanationStyle: String? = null
)
