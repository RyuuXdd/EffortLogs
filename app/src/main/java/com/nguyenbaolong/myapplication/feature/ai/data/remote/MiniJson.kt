package com.nguyenbaolong.myapplication.feature.ai.data.remote

/**
 * Lightweight, zero-dependency JSON serializer and parser for pure Kotlin / JVM unit tests.
 * Avoids Android's `org.json` stub limitations in local `testDebugUnitTest` runs.
 */
object MiniJson {

    fun stringify(value: Any?): String = buildString {
        appendJsonValue(this, value)
    }

    fun parse(json: String): Any? {
        val parser = Parser(json)
        parser.skipWhitespace()
        val result = parser.readValue()
        parser.skipWhitespace()
        if (!parser.isAtEnd()) {
            throw IllegalArgumentException("Unexpected trailing JSON content at index ${parser.index}")
        }
        return result
    }

    @Suppress("UNCHECKED_CAST")
    fun parseObject(json: String): Map<String, Any?> {
        val parsed = parse(json)
        return parsed as? Map<String, Any?>
            ?: throw IllegalArgumentException("Expected JSON object")
    }

    /**
     * Extracts the first valid JSON object embedded inside arbitrary text (e.g., markdown fences).
     * Returns null if no valid JSON object is found.
     */
    fun extractFirstJsonObject(text: String): Map<String, Any?>? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        var i = 0
        while (i < trimmed.length) {
            if (trimmed[i] == '{') {
                val endIndex = findMatchingBrace(trimmed, i)
                if (endIndex != -1) {
                    val candidate = trimmed.substring(i, endIndex + 1)
                    val parsed = runCatching { parseObject(candidate) }.getOrNull()
                    if (parsed != null) return parsed
                }
            }
            i++
        }
        return null
    }

    private fun findMatchingBrace(text: String, startIndex: Int): Int {
        var depth = 0
        var inString = false
        var escaped = false

        for (idx in startIndex until text.length) {
            val ch = text[idx]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return idx
                    }
                }
            }
        }
        return -1
    }

    private fun appendJsonValue(sb: StringBuilder, value: Any?) {
        when (value) {
            null -> sb.append("null")
            is Boolean -> sb.append(if (value) "true" else "false")
            is Int, is Long -> sb.append(value.toString())
            is Double -> {
                if (value.isNaN() || value.isInfinite()) sb.append("null")
                else sb.append(value.toString())
            }
            is Float -> {
                if (value.isNaN() || value.isInfinite()) sb.append("null")
                else sb.append(value.toString())
            }
            is String -> appendEscapedString(sb, value)
            is Map<*, *> -> {
                sb.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    appendEscapedString(sb, k?.toString() ?: "")
                    sb.append(':')
                    appendJsonValue(sb, v)
                }
                sb.append('}')
            }
            is Iterable<*> -> {
                sb.append('[')
                var first = true
                for (item in value) {
                    if (!first) sb.append(',')
                    first = false
                    appendJsonValue(sb, item)
                }
                sb.append(']')
            }
            else -> appendEscapedString(sb, value.toString())
        }
    }

    private fun appendEscapedString(sb: StringBuilder, text: String) {
        sb.append('"')
        for (ch in text) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append("\\u")
                        sb.append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
    }

    private class Parser(private val input: String) {
        var index: Int = 0
            private set

        fun isAtEnd(): Boolean = index >= input.length

        fun skipWhitespace() {
            while (index < input.length && input[index] in charArrayOf(' ', '\t', '\n', '\r')) {
                index++
            }
        }

        fun readValue(): Any? {
            skipWhitespace()
            if (isAtEnd()) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val ch = input[index]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected character '$ch' at index $index")
            }
        }

        private fun readObject(): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val map = linkedMapOf<String, Any?>()
            if (peek() == '}') {
                index++
                return map
            }
            while (true) {
                skipWhitespace()
                if (peek() != '"') throw IllegalArgumentException("Expected string key at index $index")
                val key = readString()
                skipWhitespace()
                expect(':')
                val value = readValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return map
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at index $index")
                }
            }
        }

        private fun readArray(): List<Any?> {
            expect('[')
            skipWhitespace()
            val list = mutableListOf<Any?>()
            if (peek() == ']') {
                index++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return list
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at index $index")
                }
            }
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (index < input.length) {
                val ch = input[index++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (index >= input.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = input[index++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (index + 4 > input.length) {
                                    throw IllegalArgumentException("Invalid unicode escape at index $index")
                                }
                                val hex = input.substring(index, index + 4)
                                val code = hex.toIntOrNull(16)
                                    ?: throw IllegalArgumentException("Invalid hex '$hex' at index $index")
                                sb.append(code.toChar())
                                index += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun readNumber(): Number {
            val start = index
            if (input[index] == '-') index++
            var hasDigits = false
            while (index < input.length && input[index] in '0'..'9') {
                index++
                hasDigits = true
            }
            if (!hasDigits) throw IllegalArgumentException("Invalid number at index $start")

            var isFloat = false
            if (index < input.length && input[index] == '.') {
                isFloat = true
                index++
                var fracDigits = false
                while (index < input.length && input[index] in '0'..'9') {
                    index++
                    fracDigits = true
                }
                if (!fracDigits) throw IllegalArgumentException("Invalid fraction at index $start")
            }

            if (index < input.length && (input[index] == 'e' || input[index] == 'E')) {
                isFloat = true
                index++
                if (index < input.length && (input[index] == '+' || input[index] == '-')) index++
                var expDigits = false
                while (index < input.length && input[index] in '0'..'9') {
                    index++
                    expDigits = true
                }
                if (!expDigits) throw IllegalArgumentException("Invalid exponent at index $start")
            }

            val token = input.substring(start, index)
            return if (!isFloat) {
                token.toLongOrNull() ?: token.toDouble()
            } else {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$token'")
            }
        }

        private fun <T> readLiteral(literal: String, result: T): T {
            if (!input.startsWith(literal, index)) {
                throw IllegalArgumentException("Invalid literal at index $index")
            }
            index += literal.length
            return result
        }

        private fun peek(): Char {
            if (index >= input.length) throw IllegalArgumentException("Unexpected end of JSON")
            return input[index]
        }

        private fun expect(expected: Char) {
            if (index >= input.length || input[index] != expected) {
                throw IllegalArgumentException("Expected '$expected' at index $index")
            }
            index++
        }
    }
}
