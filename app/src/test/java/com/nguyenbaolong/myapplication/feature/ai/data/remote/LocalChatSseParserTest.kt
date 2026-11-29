package com.nguyenbaolong.myapplication.feature.ai.data.remote

import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalChatSseParserTest {

    @Test
    fun parseSseLineHandlesTokensDoneErrorsAndComments() {
        assertEquals(
            SseEvent.Token("Xin "),
            LocalChatApiClient.parseSseLine("""data: {"token": "Xin "}""")
        )
        assertEquals(
            SseEvent.Token("chào!\n"),
            LocalChatApiClient.parseSseLine("""data: {"token": "chào!\n"}""")
        )
        assertEquals(
            SseEvent.Token("Hello "),
            LocalChatApiClient.parseSseLine("""data: {"content": "Hello "}""")
        )
        assertEquals(
            SseEvent.Token("World"),
            LocalChatApiClient.parseSseLine("""data: {"choices": [{"delta": {"content": "World"}}]}""")
        )
        assertEquals(
            SseEvent.Done,
            LocalChatApiClient.parseSseLine("data: [DONE]")
        )
        assertEquals(
            SseEvent.Error("busy"),
            LocalChatApiClient.parseSseLine("""data: {"error": "busy"}""")
        )
        assertEquals(
            SseEvent.Ignore,
            LocalChatApiClient.parseSseLine(": keep-alive")
        )
        assertEquals(
            SseEvent.Ignore,
            LocalChatApiClient.parseSseLine("")
        )
    }

    @Test
    fun parseHttpErrorMapsServerStatusCodesAndRetryAfter() {
        val rateLimited = LocalChatApiClient.parseHttpError(
            statusCode = 429,
            errorBody = """{"detail":"Bạn hỏi quá nhanh"}""",
            retryAfterHeader = "30"
        )
        assertEquals(AiErrorKind.RATE_LIMITED, rateLimited.kind)
        assertEquals(30, rateLimited.retryAfterSeconds)
        assertEquals("Bạn hỏi quá nhanh", rateLimited.serverDetail)

        val busy = LocalChatApiClient.parseHttpError(
            statusCode = 503,
            errorBody = """{"detail":"Server đang bận"}""",
            retryAfterHeader = "10"
        )
        assertEquals(AiErrorKind.SERVER_BUSY, busy.kind)
        assertEquals(10, busy.retryAfterSeconds)

        assertEquals(
            AiErrorKind.UNAUTHORIZED,
            LocalChatApiClient.parseHttpError(401, """{"detail":"Token không hợp lệ"}""", null).kind
        )
        assertEquals(
            AiErrorKind.PERSONA_NOT_FOUND,
            LocalChatApiClient.parseHttpError(404, """{"detail":"Missing persona"}""", null).kind
        )
        assertEquals(
            AiErrorKind.GENERATION_FAILED,
            LocalChatApiClient.parseHttpError(500, """{"detail":"Lỗi sinh văn bản"}""", null).kind
        )
    }

    @Test
    fun normalizeBaseUrlAcceptsHttpAndHttpsAndStripsTrailingSlash() {
        assertEquals(
            "http://10.0.2.2:8000",
            LocalChatApiClient.normalizeBaseUrl("  http://10.0.2.2:8000/  ")
        )
        assertEquals(
            "https://ai.example.com",
            LocalChatApiClient.normalizeBaseUrl("https://ai.example.com///")
        )
    }

    @Test
    fun normalizeBaseUrlRejectsInvalidUrls() {
        val invalidInputs = listOf("", "   ", "ftp://10.0.2.2:8000", "10.0.2.2:8000")
        invalidInputs.forEach { bad ->
            val threw = runCatching { LocalChatApiClient.normalizeBaseUrl(bad) }.isFailure
            assertTrue("Expected failure for '$bad'", threw)
        }
    }
}
