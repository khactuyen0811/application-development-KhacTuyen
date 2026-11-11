package com.example.asm_dong.data.remote

import retrofit2.HttpException
import java.io.IOException

/** Maps network/backend failures to user facing messages. */
object NetworkError {

    fun userMessage(error: Throwable): String = when (error) {
        is ApiException -> error.message
        is HttpException -> httpMessage(error.code(), error)
        is IOException -> "Cannot reach the server. Check your connection and try again."
        else -> error.message ?: "Something went wrong. Please try again."
    }

    private fun httpMessage(status: Int, error: HttpException): String = when (status) {
        400, 422 -> parsedMessage(error) ?: "The request was rejected by the server."
        401 -> "Your session expired. Please log in again."
        403 -> "You are not allowed to do that."
        404 -> "The requested item could not be found."
        429 -> "Too many requests. Please wait a moment."
        500, 502, 503 -> parsedMessage(error) ?: "The server is unavailable right now."
        else -> parsedMessage(error) ?: "Request failed (HTTP $status)."
    }

    private fun parsedMessage(error: HttpException): String? = runCatching {
        val body = error.response()?.errorBody()?.string().orEmpty()
        ApiClient.gson.fromJson(body, ApiEnvelope::class.java)?.error?.message
    }.getOrNull()

    /** Converts a Retrofit [HttpException] into an [ApiException]. */
    fun toApiException(error: HttpException): ApiException {
        val code = runCatching {
            val body = error.response()?.errorBody()?.string().orEmpty()
            ApiClient.gson.fromJson(body, ApiEnvelope::class.java)?.error?.code
        }.getOrNull()
        return ApiException(error.code(), code, httpMessage(error.code(), error))
    }
}

/** Runs [block] and wraps failures into [Result.failure] with readable messages. */
suspend fun <T> safeApiCall(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (error: ApiException) {
    Result.failure(error)
} catch (error: HttpException) {
    Result.failure(NetworkError.toApiException(error))
} catch (error: IOException) {
    Result.failure(ApiException(0, "NETWORK_ERROR", NetworkError.userMessage(error)))
}
