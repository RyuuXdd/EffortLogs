package com.nguyenbaolong.myapplication.feature.ai.domain

import kotlinx.coroutines.flow.Flow

/**
 * Domain boundary for communicating with the optional LocalChat AI backend (`server.py`).
 * Other features (such as Planner and Profile) must depend only on this interface or UseCases.
 */
interface AiRepository {
    suspend fun checkHealth(): Result<AiHealthStatus>
    suspend fun registerDevice(forceRefresh: Boolean = false): Result<String>
    suspend fun sendMessage(message: String, history: List<AiChatMessage> = emptyList()): Result<String>
    fun streamMessage(message: String, history: List<AiChatMessage> = emptyList()): Flow<String>
}
