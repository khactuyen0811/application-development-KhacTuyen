package com.example.asm_dong.data.remote.auth

import com.example.asm_dong.data.remote.ApiEnvelope
import retrofit2.http.Body
import retrofit2.http.POST

/** Retrofit contract for the authentication endpoints. */
interface AuthApi {

    /** Creates a new account. */
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): ApiEnvelope<AuthResponse>

    /** Signs an existing account in. */
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): ApiEnvelope<AuthResponse>

    /** Invalidates the current session server side. */
    @POST("auth/logout")
    suspend fun logout(): ApiEnvelope<StatusResponse>

    /** Verifies a two-factor authentication code. */
    @POST("auth/2fa/verify")
    suspend fun verifyTwoFactor(@Body request: TwoFactorVerifyRequest): ApiEnvelope<StatusResponse>

    /** Issues a fresh JWT for the current session. */
    @POST("auth/refresh")
    suspend fun refresh(): ApiEnvelope<TokenResponse>
}
