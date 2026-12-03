package com.example.asm_dong.data.remote

import retrofit2.HttpException
import java.io.IOException

/** Maps network/backend failures to user facing messages. */
object NetworkError {

    fun userMessage(error: Throwable): String = when (error) {
        is ApiException -> error.message
        is HttpException -> httpMessage(error.code(), parseHttpError(error))
        is IOException -> "Cannot reach the server. Check your connection and try again."
        else -> error.message ?: "Something went wrong. Please try again."
    }

    private fun httpMessage(status: Int, parsed: ParsedHttpError): String = when (status) {
        400, 422 -> parsed.message ?: "The request was rejected by the server."
        401 -> "Your session expired. Please log in again."
        403 -> "You are not allowed to do that."
        404 -> "The requested item could not be found."
        429 -> "Too many requests. Please wait a moment."
        500, 502, 503 -> parsed.message ?: "The server is unavailable right now."
        else -> parsed.message ?: "Request failed (HTTP $status)."
    }

    private fun parseHttpError(error: HttpException): ParsedHttpError = runCatching {
        val body = error.response()?.errorBody()?.string().orEmpty()
        val envelope = ApiClient.gson.fromJson(body, ApiEnvelope::class.java)
        ParsedHttpError(envelope?.error?.code, envelope?.error?.message)
    }.getOrDefault(ParsedHttpError(null, null))

    /** Converts a Retrofit [HttpException] into an [ApiException]. */
    fun toApiException(error: HttpException): ApiException {
        val parsed = parseHttpError(error)
        return ApiException(error.code(), parsed.code, httpMessage(error.code(), parsed))
    }

    private data class ParsedHttpError(val code: String?, val message: String?)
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
