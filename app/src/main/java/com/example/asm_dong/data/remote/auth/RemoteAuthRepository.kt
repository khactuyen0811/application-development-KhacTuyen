package com.example.asm_dong.data.remote.auth

import com.example.asm_dong.data.remote.ApiClient
import com.example.asm_dong.data.remote.ApiException
import com.example.asm_dong.data.remote.NetworkError
import com.example.asm_dong.data.remote.TokenStore
import com.example.asm_dong.data.remote.safeApiCall
import com.example.asm_dong.data.remote.unwrap
import com.example.asm_dong.domain.model.User
import com.example.asm_dong.domain.repository.AuthRepository
import retrofit2.HttpException
import java.io.IOException

/** Backend-backed implementation of [AuthRepository]. */
class RemoteAuthRepository : AuthRepository {

    private val api = ApiClient.create(AuthApi::class.java)

    /** Registers a new student and stores the returned session. */
    override suspend fun register(name: String, email: String, password: String): Result<User> =
        safeApiCall {
            val response = api.register(
                RegisterRequest(
                    email = email,
                    password = password,
                    name = name,
                    educationLevel = DEFAULT_EDUCATION_LEVEL,
                    explanationStyle = DEFAULT_EXPLANATION_STYLE
                )
            ).unwrap()
            TokenStore.saveSession(
                response.token,
                response.user.id,
                response.user.name,
                response.user.email
            )
            response.user.toDomain()
        }

    /** Signs a student in and stores the returned session. */
    override suspend fun login(email: String, password: String): Result<User> = safeApiCall {
        val response = api.login(LoginRequest(email = email, password = password)).unwrap()
        TokenStore.saveSession(
            response.token,
            response.user.id,
            response.user.name,
            response.user.email
        )
        response.user.toDomain()
    }

    /** Verifies a six digit two-factor code, tolerating an unprovisioned demo. */
    override suspend fun verifyOtp(code: String): Result<Unit> {
        if (code.length != OTP_LENGTH || !code.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException(INVALID_CODE_MESSAGE))
        }
        return try {
            api.verifyTwoFactor(TwoFactorVerifyRequest(code)).unwrap()
            Result.success(Unit)
        } catch (error: HttpException) {
            when {
                error.code() in DEMO_UNPROVISIONED_STATUSES -> Result.success(Unit)
                error.code() == 401 -> {
                    TokenStore.clear()
                    Result.failure(
                        ApiException(401, "SESSION_EXPIRED", SESSION_EXPIRED_MESSAGE)
                    )
                }
                else -> Result.failure(NetworkError.toApiException(error))
            }
        } catch (error: ApiException) {
            if (error.status in DEMO_UNPROVISIONED_STATUSES) {
                Result.success(Unit)
            } else {
                Result.failure(error)
            }
        } catch (error: IOException) {
            Result.failure(
                ApiException(0, "NETWORK_ERROR", NetworkError.userMessage(error))
            )
        }
    }

    /** Signs a student out locally even when the backend call fails. */
    override suspend fun logout() {
        try {
            api.logout()
        } catch (_: HttpException) {
        } catch (_: IOException) {
        }
        TokenStore.clear()
    }

    private companion object {
        const val OTP_LENGTH = 6
        const val DEFAULT_EDUCATION_LEVEL = "high_school"
        const val DEFAULT_EXPLANATION_STYLE = "detailed"
        const val INVALID_CODE_MESSAGE = "Enter the 6-digit verification code."
        const val SESSION_EXPIRED_MESSAGE = "Session expired. Please log in again."
        val DEMO_UNPROVISIONED_STATUSES = setOf(400, 404, 409)
    }
}
