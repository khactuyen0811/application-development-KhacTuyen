package com.example.asm_dong.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiEnvelopeTest {

    @Test
    fun unwrap_returnsData_whenSuccessIsTrue() {
        val envelope = ApiEnvelope(success = true, data = "payload")

        val result = envelope.unwrap()

        assertEquals("payload", result)
    }

    @Test
    fun unwrap_throwsApiException_withCodeAndMessage_whenSuccessIsFalse() {
        val envelope = ApiEnvelope<String>(
            success = false,
            data = null,
            message = "Top level message",
            error = ApiErrorPayload(code = "VALIDATION_ERROR", message = "Name is required")
        )

        val error = runCatching { envelope.unwrap() }.exceptionOrNull()

        assertTrue(error is ApiException)
        val apiError = error as ApiException
        assertEquals("VALIDATION_ERROR", apiError.code)
        assertEquals("Name is required", apiError.message)
    }

    @Test
    fun unwrap_throwsApiException_whenDataIsNull() {
        val envelope = ApiEnvelope<String>(success = true, data = null)

        val error = runCatching { envelope.unwrap() }.exceptionOrNull()

        assertTrue(error is ApiException)
        assertTrue((error as ApiException).message.isNotBlank())
    }
}
