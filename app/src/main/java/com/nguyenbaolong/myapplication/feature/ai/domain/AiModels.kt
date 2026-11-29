package com.nguyenbaolong.myapplication.feature.ai.domain

import java.util.UUID

enum class AiChatRole {
    USER,
    ASSISTANT
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: AiChatRole,
    val content: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isError: Boolean = false
)

data class AiHealthStatus(
    val isHealthy: Boolean,
    val status: String,
    val queueCount: Int
)

enum class AiErrorKind {
    DISABLED,
    INVALID_URL,
    UNAUTHORIZED,
    PERSONA_NOT_FOUND,
    RATE_LIMITED,
    SERVER_BUSY,
    GENERATION_FAILED,
    NETWORK_ERROR,
    TIMEOUT,
    EMPTY_MESSAGE
}

class AiException(
    val kind: AiErrorKind,
    val retryAfterSeconds: Int? = null,
    val serverDetail: String? = null,
    message: String? = null,
    cause: Throwable? = null
) : Exception(message ?: serverDetail ?: kind.name, cause)
