package com.example.asm_dong.data.remote

import com.google.gson.JsonElement

/**
 * Envelope used by every backend response:
 * `{ "success": true, "data": {...}, "message": "..." }`.
 */
data class ApiEnvelope<T>(
    val success: Boolean = false,
    val data: T? = null,
    val message: String? = null,
    val error: ApiErrorPayload? = null
)

/** Error payload of a failed backend response. */
data class ApiErrorPayload(
    val code: String? = null,
    val message: String? = null,
    val details: JsonElement? = null
)

/** Pagination block returned by list endpoints. */
data class Pagination(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    val totalPages: Int = 0
)

/** One page of list data (`{ items, pagination }`). */
data class PagedData<T>(
    val items: List<T> = emptyList(),
    val pagination: Pagination? = null
)

/** Failure raised when the backend returns `success = false` or no payload. */
class ApiException(
    val status: Int,
    val code: String?,
    override val message: String
) : Exception(message)

/**
 * Returns [ApiEnvelope.data] or throws an [ApiException] carrying the backend
 * error code/message when the call was not successful.
 */
fun <T> ApiEnvelope<T>.unwrap(): T {
    val body = data
    if (!success || body == null) {
        throw ApiException(
            status = 400,
            code = error?.code,
            message = error?.message ?: message ?: "Unexpected server response"
        )
    }
    return body
}
