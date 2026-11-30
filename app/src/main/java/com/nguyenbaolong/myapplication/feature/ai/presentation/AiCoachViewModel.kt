package com.nguyenbaolong.myapplication.feature.ai.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatMessage
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatRole
import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind
import com.nguyenbaolong.myapplication.feature.ai.domain.AiException
import com.nguyenbaolong.myapplication.feature.ai.domain.AiHealthStatus
import com.nguyenbaolong.myapplication.feature.ai.domain.AiRepository
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AiCoachUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val isStreaming: Boolean = false,
    val isCheckingHealth: Boolean = false,
    val healthStatus: AiHealthStatus? = null,
    val healthErrorKind: AiErrorKind? = null,
    val serverEnabled: Boolean = true,
    val shareContextEnabled: Boolean = false,
    val lastErrorKind: AiErrorKind? = null,
    val lastRetryAfterSeconds: Int? = null
)

class AiCoachViewModel(
    private val aiRepository: AiRepository,
    private val settingsManager: SettingsManager,
    private val contextProvider: suspend () -> String? = { null },
    externalScope: CoroutineScope? = null,
    private val tokenFlushIntervalMs: Long = DEFAULT_TOKEN_FLUSH_INTERVAL_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    companion object {
        const val DEFAULT_TOKEN_FLUSH_INTERVAL_MS: Long = 40L
    }

    private val scope: CoroutineScope = externalScope ?: viewModelScope

    private val _uiState = MutableStateFlow(
        settingsManager.settings.value.let { settings ->
            AiCoachUiState(
                serverEnabled = settings.aiServerEnabled,
                shareContextEnabled = settings.aiShareContextEnabled
            )
        }
    )
    val uiState: StateFlow<AiCoachUiState> = _uiState.asStateFlow()

    private var activeStreamJob: Job? = null
    private var activeAssistantId: String? = null
    private var activeStreamBuilder: StringBuilder? = null
    private var streamGeneration = 0L

    init {
        scope.launch {
            settingsManager.settings.collect { settings ->
                _uiState.update { state ->
                    state.copy(
                        serverEnabled = settings.aiServerEnabled,
                        shareContextEnabled = settings.aiShareContextEnabled
                    )
                }
            }
        }
    }

    fun refreshHealth() {
        scope.launch {
            _uiState.update { it.copy(isCheckingHealth = true, healthErrorKind = null) }
            val result = aiRepository.checkHealth()
            result.fold(
                onSuccess = { status ->
                    _uiState.update {
                        it.copy(
                            isCheckingHealth = false,
                            healthStatus = status,
                            healthErrorKind = null
                        )
                    }
                },
                onFailure = { error ->
                    val kind = (error as? AiException)?.kind ?: AiErrorKind.NETWORK_ERROR
                    _uiState.update {
                        it.copy(
                            isCheckingHealth = false,
                            healthStatus = null,
                            healthErrorKind = kind
                        )
                    }
                }
            )
        }
    }

    fun sendMessage(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || _uiState.value.isStreaming) return

        val historySnapshot = _uiState.value.messages.filter { !it.isError && it.content.isNotBlank() }
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            role = AiChatRole.USER,
            content = trimmed
        )
        val assistantId = UUID.randomUUID().toString()
        val assistantPlaceholder = AiChatMessage(
            id = assistantId,
            role = AiChatRole.ASSISTANT,
            content = "",
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg + assistantPlaceholder,
                isStreaming = true,
                lastErrorKind = null,
                lastRetryAfterSeconds = null
            )
        }

        launchStream(
            userPrompt = trimmed,
            historySnapshot = historySnapshot,
            assistantId = assistantId
        )
    }

    fun retryLastError() {
        if (_uiState.value.isStreaming) return
        val currentMessages = _uiState.value.messages
        val lastErrorIdx = currentMessages.indexOfLast { it.isError && it.role == AiChatRole.ASSISTANT }
        if (lastErrorIdx <= 0) return

        val lastUserMsg = currentMessages.subList(0, lastErrorIdx)
            .lastOrNull { it.role == AiChatRole.USER }
            ?: return

        val trimmedWithoutError = currentMessages.filterIndexed { index, _ -> index != lastErrorIdx }
        val historySnapshot = trimmedWithoutError
            .dropLastWhile { it.id != lastUserMsg.id }
            .dropLast(1)
            .filter { !it.isError && it.content.isNotBlank() }

        val newAssistantId = UUID.randomUUID().toString()
        val placeholder = AiChatMessage(
            id = newAssistantId,
            role = AiChatRole.ASSISTANT,
            content = "",
            isStreaming = true
        )

        _uiState.update {
            it.copy(
                messages = trimmedWithoutError + placeholder,
                isStreaming = true,
                lastErrorKind = null,
                lastRetryAfterSeconds = null
            )
        }

        launchStream(
            userPrompt = lastUserMsg.content,
            historySnapshot = historySnapshot,
            assistantId = newAssistantId
        )
    }

    private fun launchStream(
        userPrompt: String,
        historySnapshot: List<AiChatMessage>,
        assistantId: String
    ) {
        activeStreamJob?.cancel()
        val generation = ++streamGeneration
        activeAssistantId = assistantId
        val builder = StringBuilder()
        activeStreamBuilder = builder
        activeStreamJob = scope.launch {
            var lastFlushMs = 0L
            // A cancelled/older stream must never touch the UI state of a newer one.
            fun isCurrent() = generation == streamGeneration
            try {
                val contextSummary = if (settingsManager.settings.value.aiShareContextEnabled) {
                    runCatching { contextProvider() }.getOrNull()?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val requestText = if (contextSummary != null) {
                    "[EffortLogs Context: $contextSummary]\n\n$userPrompt"
                } else {
                    userPrompt
                }

                aiRepository.streamMessage(
                    message = requestText,
                    history = historySnapshot
                ).collect { chunk ->
                    builder.append(chunk)
                    val now = nowMs()
                    if (lastFlushMs == 0L || chunk.contains('\n') || now - lastFlushMs >= tokenFlushIntervalMs) {
                        lastFlushMs = now
                        val updatedText = builder.toString()
                        updateAssistantMessage(assistantId) { msg ->
                            msg.copy(content = updatedText, isStreaming = true)
                        }
                    }
                }

                if (!isCurrent()) return@launch
                activeStreamBuilder = null
                val finalText = builder.toString().trim()
                if (finalText.isEmpty()) {
                    updateAssistantMessage(assistantId) { msg ->
                        msg.copy(
                            content = "",
                            isStreaming = false,
                            isError = true
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isStreaming = false,
                            lastErrorKind = AiErrorKind.GENERATION_FAILED
                        )
                    }
                } else {
                    updateAssistantMessage(assistantId) { msg ->
                        msg.copy(content = finalText, isStreaming = false, isError = false)
                    }
                    _uiState.update { it.copy(isStreaming = false) }
                }
            } catch (e: CancellationException) {
                // stopStreaming() / a newer stream already settled the UI state.
                if (isCurrent()) finalizeStopped(assistantId)
                throw e
            } catch (e: Throwable) {
                if (!isCurrent()) return@launch
                val aiEx = e as? AiException
                val kind = aiEx?.kind ?: AiErrorKind.NETWORK_ERROR
                updateAssistantMessage(assistantId) { msg ->
                    msg.copy(
                        content = builder.toString().trim(),
                        isStreaming = false,
                        isError = true
                    )
                }
                _uiState.update {
                    it.copy(
                        isStreaming = false,
                        lastErrorKind = kind,
                        lastRetryAfterSeconds = aiEx?.retryAfterSeconds
                    )
                }
            }
        }
    }

    fun stopStreaming() {
        val job = activeStreamJob ?: return
        activeStreamJob = null
        streamGeneration++          // invalidate callbacks of the cancelled job
        job.cancel()
        val buffered = activeStreamBuilder?.toString()
        activeStreamBuilder = null
        finalizeStopped(activeAssistantId, buffered)
        activeAssistantId = null
    }

    /** Settles a stopped stream right away so the user can send again immediately. */
    private fun finalizeStopped(assistantId: String?, bufferedText: String? = null) {
        _uiState.update { state ->
            val updated = state.messages.mapNotNull { msg ->
                if (msg.id == assistantId && msg.isStreaming) {
                    val settled = (bufferedText ?: msg.content).trim()
                    if (settled.isEmpty()) null else msg.copy(content = settled, isStreaming = false)
                } else {
                    msg
                }
            }
            state.copy(messages = updated, isStreaming = false)
        }
    }

    fun clearChat() {
        stopStreaming()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                isStreaming = false,
                lastErrorKind = null,
                lastRetryAfterSeconds = null
            )
        }
    }

    fun setShareContextEnabled(enabled: Boolean) {
        settingsManager.setAiShareContextEnabled(enabled)
    }

    private fun updateAssistantMessage(
        assistantId: String,
        transform: (AiChatMessage) -> AiChatMessage
    ) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == assistantId) transform(msg) else msg
                }
            )
        }
    }
}