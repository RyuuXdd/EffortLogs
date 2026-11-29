package com.nguyenbaolong.myapplication.feature.ai.presentation

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

object MarkdownTextParser {

    fun parse(
        rawText: String,
        isStreaming: Boolean = false
    ): AnnotatedString {
        if (rawText.isEmpty()) return AnnotatedString("")
        val text = if (isStreaming) "$rawText ▍" else rawText

        return buildAnnotatedString {
            var index = 0
            val len = text.length

            while (index < len) {
                if (isHeaderStart(text, index)) {
                    val headerEnd = findHeaderEnd(text, index)
                    val headerPrefixEnd = findHeaderPrefixEnd(text, index)
                    val content = text.substring(headerPrefixEnd, headerEnd)
                    append(parseInlineMarkdown(content, SpanStyle(fontWeight = FontWeight.Bold)))
                    index = headerEnd
                } else {
                    val nextLineEnd = text.indexOf('\n', index).let { if (it == -1) len else it + 1 }
                    val line = text.substring(index, nextLineEnd)
                    append(parseInlineMarkdown(line))
                    index = nextLineEnd
                }
            }
        }
    }

    private fun parseInlineMarkdown(
        text: String,
        baseStyle: SpanStyle = SpanStyle()
    ): AnnotatedString = buildAnnotatedString {
        var index = 0
        val len = text.length
        val plainBuffer = StringBuilder()

        fun flushBuffer() {
            if (plainBuffer.isNotEmpty()) {
                val str = plainBuffer.toString()
                plainBuffer.clear()
                if (baseStyle != SpanStyle()) {
                    withStyle(baseStyle) { append(str) }
                } else {
                    append(str)
                }
            }
        }

        while (index < len) {
            when {
                startsWith(text, index, "***") || startsWith(text, index, "___") -> {
                    flushBuffer()
                    val marker = text.substring(index, index + 3)
                    val closing = text.indexOf(marker, index + 3)
                    val newStyle = baseStyle.copy(
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic
                    )
                    if (closing != -1) {
                        val inner = text.substring(index + 3, closing)
                        append(parseInlineMarkdown(inner, newStyle))
                        index = closing + 3
                    } else {
                        val inner = text.substring(index + 3)
                        append(parseInlineMarkdown(inner, newStyle))
                        index = len
                    }
                }
                startsWith(text, index, "**") || startsWith(text, index, "__") -> {
                    flushBuffer()
                    val marker = text.substring(index, index + 2)
                    val closing = text.indexOf(marker, index + 2)
                    val newStyle = baseStyle.copy(
                        fontWeight = FontWeight.Bold,
                        fontStyle = baseStyle.fontStyle ?: FontStyle.Normal
                    )
                    if (closing != -1) {
                        val inner = text.substring(index + 2, closing)
                        append(parseInlineMarkdown(inner, newStyle))
                        index = closing + 2
                    } else {
                        val inner = text.substring(index + 2)
                        append(parseInlineMarkdown(inner, newStyle))
                        index = len
                    }
                }
                startsWith(text, index, "*") || startsWith(text, index, "_") -> {
                    val marker = text.substring(index, index + 1)
                    val isAtLineStart = index == 0 || text[index - 1] == '\n'
                    val isSpaceAfter = index + 1 < len && text[index + 1] == ' '

                    if (isAtLineStart && isSpaceAfter) {
                        plainBuffer.append(marker)
                        index++
                    } else {
                        val closing = text.indexOf(marker, index + 1)
                        val nextNewline = text.indexOf('\n', index + 1)
                        if (closing != -1 && (nextNewline == -1 || closing < nextNewline)) {
                            flushBuffer()
                            val inner = text.substring(index + 1, closing)
                            val newStyle = baseStyle.copy(fontStyle = FontStyle.Italic)
                            append(parseInlineMarkdown(inner, newStyle))
                            index = closing + 1
                        } else {
                            plainBuffer.append(marker)
                            index++
                        }
                    }
                }
                else -> {
                    plainBuffer.append(text[index])
                    index++
                }
            }
        }
        flushBuffer()
    }

    private fun startsWith(text: String, index: Int, prefix: String): Boolean {
        return text.regionMatches(index, prefix, 0, prefix.length)
    }

    private fun isHeaderStart(text: String, index: Int): Boolean {
        if (index != 0 && text[index - 1] != '\n') return false
        var i = index
        while (i < text.length && text[i] == '#') {
            i++
        }
        val count = i - index
        return count in 1..4 && i < text.length && text[i] == ' '
    }

    private fun findHeaderPrefixEnd(text: String, index: Int): Int {
        var i = index
        while (i < text.length && text[i] == '#') {
            i++
        }
        if (i < text.length && text[i] == ' ') i++
        return i
    }

    private fun findHeaderEnd(text: String, index: Int): Int {
        val newline = text.indexOf('\n', index)
        return if (newline != -1) newline else text.length
    }
}
