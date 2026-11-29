package com.nguyenbaolong.myapplication.feature.ai.data.remote

import com.nguyenbaolong.myapplication.feature.ai.domain.AiHealthStatus

data class ChatMessagePayload(
    val role: String,
    val content: String
)

data class ChatRequestPayload(
    val message: String,
    val history: List<ChatMessagePayload> = emptyList(),
    val persona: String? = null
)

sealed interface SseEvent {
    data class Token(val text: String) : SseEvent
    data object Done : SseEvent
    data class Error(val code: String) : SseEvent
    data object Ignore : SseEvent
}

interface LocalChatClient {
    suspend fun checkHealth(baseUrl: String): AiHealthStatus
    suspend fun register(baseUrl: String, appKey: String): String
    suspend fun chat(baseUrl: String, token: String, request: ChatRequestPayload): String
    fun chatStream(baseUrl: String, token: String, request: ChatRequestPayload): kotlinx.coroutines.flow.Flow<String>
}
