package com.nguyenbaolong.myapplication.feature.ai.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniJsonTest {

    @Test
    fun stringifyAndParseRoundTripsVietnameseAndEscapes() {
        val payload = linkedMapOf(
            "message" to "Học tiếng Anh 30 phút\n\"sáng nay\" \\ ghi chú",
            "history" to listOf(
                linkedMapOf("role" to "user", "content" to "Xin chào"),
                linkedMapOf("role" to "assistant", "content" to "Chào bạn!")
            ),
            "count" to 2,
            "ok" to true
        )

        val encoded = MiniJson.stringify(payload)
        val decoded = MiniJson.parseObject(encoded)

        assertEquals("Học tiếng Anh 30 phút\n\"sáng nay\" \\ ghi chú", decoded["message"])
        assertEquals(2L, decoded["count"])
        assertEquals(true, decoded["ok"])

        val history = decoded["history"] as List<*>
        assertEquals(2, history.size)
        val second = history[1] as Map<*, *>
        assertEquals("assistant", second["role"])
        assertEquals("Chào bạn!", second["content"])
    }

    @Test
    fun parseHandlesUnicodeEscapeSequences() {
        val parsed = MiniJson.parseObject("""{"token": "Xin ch\u00e0o"}""")
        assertEquals("Xin chào", parsed["token"])
    }

    @Test
    fun extractFirstJsonObjectFindsJsonInsideMarkdownFences() {
        val modelReply = """
            Here is your suggested routine:
            ```json
            {
              "goalSummary": "Morning {Focus} Sprint",
              "items": [
                {"title": "Read 15 pages", "type": "habit"}
              ]
            }
            ```
            Hope this helps!
        """.trimIndent()

        val extracted = MiniJson.extractFirstJsonObject(modelReply)
        assertNotNull(extracted)
        assertEquals("Morning {Focus} Sprint", extracted?.get("goalSummary"))
        val items = extracted?.get("items") as? List<*>
        assertTrue(items != null && items.size == 1)
    }

    @Test
    fun extractFirstJsonObjectReturnsNullWhenNoValidJsonExists() {
        assertNull(MiniJson.extractFirstJsonObject("Plain text without braces"))
        assertNull(MiniJson.extractFirstJsonObject("{not valid json"))
    }
}
