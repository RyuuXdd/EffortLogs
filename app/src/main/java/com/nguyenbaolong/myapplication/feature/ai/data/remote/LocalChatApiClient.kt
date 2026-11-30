package com.nguyenbaolong.myapplication.feature.ai.data.remote

import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind
import com.nguyenbaolong.myapplication.feature.ai.domain.AiException
import com.nguyenbaolong.myapplication.feature.ai.domain.AiHealthStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL

class LocalChatApiClient(
    private val connectTimeoutMs: Int = 10_000,
    private val readTimeoutMs: Int = 95_000,
    private val healthConnectTimeoutMs: Int = 3_000,
    private val healthReadTimeoutMs: Int = 4_000
) : LocalChatClient {

    override suspend fun checkHealth(baseUrl: String): AiHealthStatus = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl)
        val connection = openConnection(
            fullUrl = "$normalized/health",
            method = "GET",
            connectTimeout = healthConnectTimeoutMs,
            readTimeout = healthReadTimeoutMs
        )
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val errBody = readBoundedStream(connection.errorStream)
                throw parseHttpError(code, errBody, connection.getHeaderField("Retry-After"))
            }
            val body = readBoundedStream(connection.inputStream, maxChars = 16_384)
            val json = MiniJson.parseObject(body)
            val status = (json["status"] as? String).orEmpty()
            val queue = (json["queue"] as? Number)?.toInt() ?: 0
            AiHealthStatus(
                isHealthy = status.equals("ok", ignoreCase = true),
                status = status.ifBlank { "unknown" },
                queueCount = queue.coerceAtLeast(0)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw AiException(AiErrorKind.TIMEOUT, cause = e)
        } catch (e: Exception) {
            throw AiException(AiErrorKind.NETWORK_ERROR, message = e.message, cause = e)
        } finally {
            runCatching { connection.disconnect() }
        }
    }

    override suspend fun register(baseUrl: String, appKey: String): String = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl)
        val connection = openConnection("$normalized/register", method = "POST")
        try {
            if (appKey.isNotBlank()) {
                connection.setRequestProperty("X-App-Key", appKey.trim())
            }
            connection.setRequestProperty("Content-Length", "0")
            connection.doOutput = true
            connection.outputStream.use { /* empty POST body */ }

            val code = connection.responseCode
            if (code !in 200..299) {
                val errBody = readBoundedStream(connection.errorStream)
                throw parseHttpError(code, errBody, connection.getHeaderField("Retry-After"))
            }
            val body = readBoundedStream(connection.inputStream, maxChars = 16_384)
            val json = MiniJson.parseObject(body)
            val token = (json["token"] as? String).orEmpty().trim()
            if (token.isEmpty()) {
                throw AiException(AiErrorKind.NETWORK_ERROR, message = "Missing device token in /register response")
            }
            token
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiException) {
            throw e
        } catch (e: SocketTimeoutException) {
            throw AiException(AiErrorKind.TIMEOUT, cause = e)
        } catch (e: Exception) {
            throw AiException(AiErrorKind.NETWORK_ERROR, message = e.message, cause = e)
        } finally {
            runCatching { connection.disconnect() }
        }
    }

    override suspend fun chat(
        baseUrl: String,
        token: String,
        request: ChatRequestPayload
    ): String = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl)
        val connection = openConnection("$normalized/chat", method = "POST")
        try {
            connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            connection.doOutput = true

            val payloadJson = serializeChatRequest(request)
            connection.outputStream.use { os ->
                os.write(payloadJson.toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                val errBody = readBoundedStream(connection.errorStream)
                throw parseHttpError(code, errBody, connection.getHeaderField("Retry-After"))
            }
            val body = readBoundedStream(connection.inputStream, maxChars = 131_072)
            val json = MiniJson.parseObject(body)
            (json["reply"] as? String)?.trim()
                ?: throw AiException(AiErrorKind.GENERATION_FAILED, message = "Missing reply in /chat response")
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiException) {
            if (e.kind == AiErrorKind.UNAUTHORIZED ||
                e.kind == AiErrorKind.SERVER_BUSY ||
                e.kind == AiErrorKind.RATE_LIMITED
            ) {
                throw e
            }
            try {
                val sb = StringBuilder()
                chatStream(baseUrl, token, request).collect { chunk ->
                    sb.append(chunk)
                }
                val streamedReply = sb.toString().trim()
                if (streamedReply.isNotEmpty()) {
                    return@withContext streamedReply
                }
            } catch (streamErr: Exception) {
                if (streamErr is CancellationException) throw streamErr
            }
            throw e
        } catch (e: SocketTimeoutException) {
            throw AiException(AiErrorKind.TIMEOUT, cause = e)
        } catch (e: Exception) {
            try {
                val sb = StringBuilder()
                chatStream(baseUrl, token, request).collect { chunk ->
                    sb.append(chunk)
                }
                val streamedReply = sb.toString().trim()
                if (streamedReply.isNotEmpty()) {
                    return@withContext streamedReply
                }
            } catch (streamErr: Exception) {
                if (streamErr is CancellationException) throw streamErr
            }
            throw AiException(AiErrorKind.NETWORK_ERROR, message = e.message, cause = e)
        } finally {
            runCatching { connection.disconnect() }
        }
    }

    override fun chatStream(
        baseUrl: String,
        token: String,
        request: ChatRequestPayload
    ): Flow<String> = channelFlow {
        val normalized = normalizeBaseUrl(baseUrl)
        val connection = openConnection("$normalized/chat/stream", method = "POST")

        val reader = launch(Dispatchers.IO) {
            try {
                connection.setRequestProperty("Authorization", "Bearer $token")
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setRequestProperty("Accept", "text/event-stream")
                connection.doOutput = true

                val payloadJson = serializeChatRequest(request)
                connection.outputStream.use { os ->
                    os.write(payloadJson.toByteArray(Charsets.UTF_8))
                    os.flush()
                }

                val code = connection.responseCode
                if (code !in 200..299) {
                    val errBody = readBoundedStream(connection.errorStream)
                    throw parseHttpError(code, errBody, connection.getHeaderField("Retry-After"))
                }

                BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { br ->
                    while (true) {
                        val line = br.readLine() ?: break
                        when (val event = parseSseLine(line)) {
                            is SseEvent.Token -> if (event.text.isNotEmpty()) send(event.text)
                            is SseEvent.Done -> break
                            is SseEvent.Error -> {
                                val kind = if (event.code == "busy") {
                                    AiErrorKind.SERVER_BUSY
                                } else {
                                    AiErrorKind.GENERATION_FAILED
                                }
                                throw AiException(kind, serverDetail = event.code)
                            }
                            is SseEvent.Ignore -> Unit
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiException) {
                throw e
            } catch (e: SocketTimeoutException) {
                throw AiException(AiErrorKind.TIMEOUT, cause = e)
            } catch (e: Exception) {
                // disconnect() from awaitClose makes the blocking read throw IOException:
                // that is a user cancel, not a network error.
                if (!isActive) throw CancellationException("Stream cancelled", e)
                throw AiException(AiErrorKind.NETWORK_ERROR, message = e.message, cause = e)
            }
        }

        reader.invokeOnCompletion { cause -> if (cause == null) close() }

        // Runs as soon as the collector is cancelled (Stop button / dialog closed).
        // Closing the socket here frees the server slot immediately; otherwise the
        // blocking readLine() keeps the old request alive and the next one gets "busy".
        awaitClose { runCatching { connection.disconnect() } }
    }

    private fun openConnection(
        fullUrl: String,
        method: String,
        connectTimeout: Int = connectTimeoutMs,
        readTimeout: Int = readTimeoutMs
    ): HttpURLConnection {
        val conn = (URL(fullUrl).openConnection() as HttpURLConnection)
        conn.requestMethod = method
        conn.connectTimeout = connectTimeout
        conn.readTimeout = readTimeout
        conn.useCaches = false
        conn.doInput = true
        return conn
    }

    private fun readBoundedStream(stream: InputStream?, maxChars: Int = 4096): String {
        if (stream == null) return ""
        return stream.bufferedReader(Charsets.UTF_8).use { reader ->
            val sb = StringBuilder()
            val buf = CharArray(2048)
            while (sb.length < maxChars) {
                val n = reader.read(buf, 0, minOf(buf.size, maxChars - sb.length))
                if (n < 0) break
                sb.append(buf, 0, n)
            }
            sb.toString()
        }
    }

    companion object {
        fun normalizeBaseUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim().trimEnd('/')
            if (trimmed.isEmpty()) {
                throw AiException(AiErrorKind.INVALID_URL, message = "Server URL is empty")
            }
            val uri = runCatching { URI(trimmed) }.getOrNull()
                ?: throw AiException(AiErrorKind.INVALID_URL, message = "Malformed URL")
            val scheme = uri.scheme?.lowercase()
            if ((scheme != "http" && scheme != "https") || uri.host.isNullOrBlank()) {
                throw AiException(AiErrorKind.INVALID_URL, message = "URL must start with http:// or https://")
            }
            return trimmed
        }

        fun serializeChatRequest(request: ChatRequestPayload): String {
            val map = linkedMapOf<String, Any?>(
                "message" to request.message,
                "history" to request.history.map { msg ->
                    linkedMapOf(
                        "role" to msg.role,
                        "content" to msg.content
                    )
                }
            )
            if (!request.persona.isNullOrBlank()) {
                map["persona"] = request.persona.trim()
            }
            return MiniJson.stringify(map)
        }

        fun parseSseLine(rawLine: String): SseEvent {
            val line = rawLine.trimEnd('\r')
            if (!line.startsWith("data:")) return SseEvent.Ignore
            val payload = line.removePrefix("data:").trimStart()
            if (payload.isEmpty()) return SseEvent.Ignore
            if (payload == "[DONE]") return SseEvent.Done

            val json = runCatching { MiniJson.parseObject(payload) }.getOrNull() ?: return SseEvent.Ignore
            val error = json["error"] as? String
            if (!error.isNullOrBlank()) return SseEvent.Error(error)

            val token = (json["token"] as? String)
                ?: (json["text"] as? String)
                ?: (json["reply"] as? String)
                ?: (json["content"] as? String)
                ?: (json["response"] as? String)
                ?: extractOpenAiToken(json)

            if (token != null) return SseEvent.Token(token)

            return SseEvent.Ignore
        }

        @Suppress("UNCHECKED_CAST")
        private fun extractOpenAiToken(json: Map<String, Any?>): String? {
            val choices = json["choices"] as? List<*> ?: return null
            val firstChoice = choices.firstOrNull() as? Map<*, *> ?: return null
            val delta = firstChoice["delta"] as? Map<*, *>
            val contentFromDelta = delta?.get("content") as? String
            if (contentFromDelta != null) return contentFromDelta
            return firstChoice["text"] as? String
        }

        fun parseHttpError(
            statusCode: Int,
            errorBody: String,
            retryAfterHeader: String?
        ): AiException {
            val parsedDetail = runCatching { MiniJson.parseObject(errorBody)["detail"] as? String }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: errorBody.trim().take(200).ifBlank { null }
            val retryAfter = retryAfterHeader?.trim()?.toIntOrNull()

            val kind = when (statusCode) {
                401 -> AiErrorKind.UNAUTHORIZED
                404 -> AiErrorKind.PERSONA_NOT_FOUND
                429 -> AiErrorKind.RATE_LIMITED
                503 -> AiErrorKind.SERVER_BUSY
                500 -> AiErrorKind.GENERATION_FAILED
                else -> AiErrorKind.NETWORK_ERROR
            }
            return AiException(
                kind = kind,
                retryAfterSeconds = retryAfter,
                serverDetail = parsedDetail,
                message = "HTTP $statusCode${parsedDetail?.let { ": $it" } ?: ""}"
            )
        }
    }
}