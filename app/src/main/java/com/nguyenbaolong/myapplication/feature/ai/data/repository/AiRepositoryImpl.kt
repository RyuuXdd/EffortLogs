package com.nguyenbaolong.myapplication.feature.ai.data.repository

import com.nguyenbaolong.myapplication.feature.ai.data.remote.ChatMessagePayload
import com.nguyenbaolong.myapplication.feature.ai.data.remote.ChatRequestPayload
import com.nguyenbaolong.myapplication.feature.ai.data.remote.LocalChatClient
import com.nguyenbaolong.myapplication.feature.ai.data.remote.LocalChatServerConfig
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatMessage
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatRole
import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind
import com.nguyenbaolong.myapplication.feature.ai.domain.AiException
import com.nguyenbaolong.myapplication.feature.ai.domain.AiHealthStatus
import com.nguyenbaolong.myapplication.feature.ai.domain.AiRepository
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AiRepositoryImpl(
    private val client: LocalChatClient,
    private val settingsManager: SettingsManager,
    private val serverBaseUrl: String = LocalChatServerConfig.BASE_URL,
    private val appKey: String = LocalChatServerConfig.APP_KEY,
    private val persona: String? = LocalChatServerConfig.PERSONA
) : AiRepository {

    private val registerMutex = Mutex()
    private val defaultNormalizedBaseUrl: String = serverBaseUrl.trim().trimEnd('/')

    private fun resolveBaseUrl(): String {
        val custom = settingsManager.settings.value.aiServerBaseUrl.trim().trimEnd('/')
        return custom.ifEmpty { defaultNormalizedBaseUrl }
    }

    companion object {
        const val MAX_MSG_CHARS = 2000
        const val MAX_HISTORY_MESSAGES = 40
        const val MAX_BUSY_RETRIES = 3
    }

    override suspend fun checkHealth(): Result<AiHealthStatus> {
        val settings = settingsManager.settings.value
        if (!settings.aiServerEnabled) {
            return Result.failure(AiException(AiErrorKind.DISABLED))
        }
        val activeBaseUrl = resolveBaseUrl()
        return runCatchingExceptCancellation {
            client.checkHealth(activeBaseUrl)
        }
    }

    override suspend fun registerDevice(forceRefresh: Boolean): Result<String> {
        val settings = settingsManager.settings.value
        if (!settings.aiServerEnabled) {
            return Result.failure(AiException(AiErrorKind.DISABLED))
        }
        val activeBaseUrl = resolveBaseUrl()
        return runCatchingExceptCancellation {
            ensureToken(baseUrl = activeBaseUrl, forceRefresh = forceRefresh)
        }
    }

    override suspend fun sendMessage(
        message: String,
        history: List<AiChatMessage>
    ): Result<String> {
        val settings = settingsManager.settings.value
        if (!settings.aiServerEnabled) {
            return Result.failure(AiException(AiErrorKind.DISABLED))
        }

        val cleanedMessage = message.trim()
        if (cleanedMessage.isEmpty()) {
            return Result.failure(AiException(AiErrorKind.EMPTY_MESSAGE))
        }

        val activeBaseUrl = resolveBaseUrl()
        val payload = buildPayload(cleanedMessage, history, persona)
        return runCatchingExceptCancellation {
            val token = ensureToken(baseUrl = activeBaseUrl, forceRefresh = false)
            try {
                client.chat(activeBaseUrl, token, payload)
            } catch (e: AiException) {
                if (e.kind == AiErrorKind.UNAUTHORIZED) {
                    val refreshedToken = ensureToken(baseUrl = activeBaseUrl, forceRefresh = true)
                    client.chat(activeBaseUrl, refreshedToken, payload)
                } else {
                    throw e
                }
            }
        }
    }

    override fun streamMessage(
        message: String,
        history: List<AiChatMessage>
    ): Flow<String> = flow {
        val settings = settingsManager.settings.value
        if (!settings.aiServerEnabled) {
            throw AiException(AiErrorKind.DISABLED)
        }

        val cleanedMessage = message.trim()
        if (cleanedMessage.isEmpty()) {
            throw AiException(AiErrorKind.EMPTY_MESSAGE)
        }

        val activeBaseUrl = resolveBaseUrl()
        val payload = buildPayload(cleanedMessage, history, persona)
        var token = ensureToken(baseUrl = activeBaseUrl, forceRefresh = false)
        var refreshed = false
        var busyAttempts = 0

        while (true) {
            var emittedAnyToken = false
            try {
                client.chatStream(activeBaseUrl, token, payload).collect { chunk ->
                    emittedAnyToken = true
                    emit(chunk)
                }
                return@flow
            } catch (e: AiException) {
                when {
                    e.kind == AiErrorKind.UNAUTHORIZED && !emittedAnyToken && !refreshed -> {
                        refreshed = true
                        token = ensureToken(baseUrl = activeBaseUrl, forceRefresh = true)
                    }
                    // Server may still be finishing the request that was just stopped.
                    e.kind == AiErrorKind.SERVER_BUSY && !emittedAnyToken && busyAttempts < MAX_BUSY_RETRIES -> {
                        busyAttempts++
                        delay((e.retryAfterSeconds ?: 2).coerceIn(1, 5) * 1000L)
                    }
                    else -> throw e
                }
            }
        }
    }

    private suspend fun ensureToken(baseUrl: String, forceRefresh: Boolean): String = registerMutex.withLock {
        val current = settingsManager.settings.value
        val sameServer = current.aiTokenServerUrl == baseUrl
        if (!forceRefresh && sameServer && current.aiDeviceToken.isNotBlank()) {
            return@withLock current.aiDeviceToken
        }
        if (forceRefresh || !sameServer) {
            settingsManager.clearAiDeviceToken()
        }
        val newToken = client.register(
            baseUrl = baseUrl,
            appKey = appKey
        )
        settingsManager.setAiDeviceToken(newToken, baseUrl)
        newToken
    }

    private fun buildPayload(
        message: String,
        history: List<AiChatMessage>,
        persona: String?
    ): ChatRequestPayload {
        val clampedMessage = message.take(MAX_MSG_CHARS)
        val sanitizedHistory = history
            .filter { !it.isError && it.content.isNotBlank() }
            .takeLast(MAX_HISTORY_MESSAGES)
            .map { msg ->
                ChatMessagePayload(
                    role = when (msg.role) {
                        AiChatRole.USER -> "user"
                        AiChatRole.ASSISTANT -> "assistant"
                    },
                    content = msg.content.trim().take(MAX_MSG_CHARS)
                )
            }
        return ChatRequestPayload(
            message = clampedMessage,
            history = sanitizedHistory,
            persona = persona?.trim()?.takeIf { it.isNotEmpty() }
        )
    }

    private inline fun <T> runCatchingExceptCancellation(block: () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}