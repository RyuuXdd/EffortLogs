package com.nguyenbaolong.myapplication.feature.ai.presentation

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MarkdownTextParserTest {

    @Test
    fun parseBoldTextStripsAsterisksAndAppliesBoldStyle() {
        val parsed = MarkdownTextParser.parse("Đây là **in đậm** nhé")
        assertEquals("Đây là in đậm nhé", parsed.text)

        val span = parsed.spanStyles.firstOrNull { it.item.fontWeight == FontWeight.Bold }
        assertNotNull(span)
        assertEquals(7, span!!.start)
        assertEquals(13, span.end)
    }

    @Test
    fun parseItalicTextStripsAsterisksAndAppliesItalicStyle() {
        val parsed = MarkdownTextParser.parse("Đây là *in nghiêng* nhé")
        assertEquals("Đây là in nghiêng nhé", parsed.text)

        val span = parsed.spanStyles.firstOrNull { it.item.fontStyle == FontStyle.Italic }
        assertNotNull(span)
        assertEquals(7, span!!.start)
        assertEquals(17, span.end)
    }

    @Test
    fun parseBoldItalicTextAppliesBothStyles() {
        val parsed = MarkdownTextParser.parse("***Đặc biệt***")
        assertEquals("Đặc biệt", parsed.text)

        val span = parsed.spanStyles.firstOrNull {
            it.item.fontWeight == FontWeight.Bold && it.item.fontStyle == FontStyle.Italic
        }
        assertNotNull(span)
        assertEquals(0, span!!.start)
        assertEquals(8, span.end)
    }

    @Test
    fun parseHeadersFormatsHeaderLineAsBold() {
        val parsed = MarkdownTextParser.parse("### Kế hoạch\nNội dung")
        assertEquals("Kế hoạch\nNội dung", parsed.text)

        val boldSpan = parsed.spanStyles.firstOrNull { it.item.fontWeight == FontWeight.Bold }
        assertNotNull(boldSpan)
        assertEquals(0, boldSpan!!.start)
        assertEquals(8, boldSpan.end)
    }

    @Test
    fun parseStreamingAppendsCursor() {
        val parsed = MarkdownTextParser.parse("Đang **chờ", isStreaming = true)
        assertEquals("Đang chờ ▍", parsed.text)
        val boldSpan = parsed.spanStyles.firstOrNull { it.item.fontWeight == FontWeight.Bold }
        assertNotNull(boldSpan)
        assertEquals(5, boldSpan!!.start)
        assertEquals(10, boldSpan.end)
    }
}
