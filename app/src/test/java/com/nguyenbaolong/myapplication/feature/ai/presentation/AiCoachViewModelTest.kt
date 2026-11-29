package com.nguyenbaolong.myapplication.feature.ai.presentation

import android.content.SharedPreferences
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatMessage
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatRole
import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind
import com.nguyenbaolong.myapplication.feature.ai.domain.AiException
import com.nguyenbaolong.myapplication.feature.ai.domain.AiHealthStatus
import com.nguyenbaolong.myapplication.feature.ai.domain.AiRepository
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiCoachViewModelTest {

    @Test
    fun sendMessageStreamsTokensIntoAssistantMessageAndExcludesContextWhenOptOut() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs)
        val fakeRepo = FakeAiRepository(
            streamFlowFactory = { msg, _ ->
                flow {
                    emit("Xin ")
                    emit("chào! ")
                    emit("($msg)")
                }
            }
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = AiCoachViewModel(
                aiRepository = fakeRepo,
                settingsManager = settings,
                contextProvider = { "SECRET_CONTEXT_SHOULD_NOT_SEND" },
                externalScope = scope
            )

            vm.sendMessage("Lập kế hoạch hôm nay")

            val state = vm.uiState.value
            assertFalse(state.isStreaming)
            assertEquals(2, state.messages.size)
            assertEquals(AiChatRole.USER, state.messages[0].role)
            assertEquals("Lập kế hoạch hôm nay", state.messages[0].content)
            assertEquals(AiChatRole.ASSISTANT, state.messages[1].role)
            assertEquals("Xin chào! (Lập kế hoạch hôm nay)", state.messages[1].content)
            assertFalse(fakeRepo.lastStreamMessage!!.contains("SECRET_CONTEXT"))
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun sendMessageAttachesContextOnlyWhenOptInEnabledAndShowsVisiblePromptCleanly() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs).apply {
            setAiShareContextEnabled(true)
        }
        val fakeRepo = FakeAiRepository(
            streamFlowFactory = { _, _ ->
                flow { emit("Focus on task #1.") }
            }
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = AiCoachViewModel(
                aiRepository = fakeRepo,
                settingsManager = settings,
                contextProvider = { "Tasks today: 1/3 done" },
                externalScope = scope
            )

            vm.sendMessage("What next?")

            assertTrue(fakeRepo.lastStreamMessage!!.contains("Tasks today: 1/3 done"))
            assertTrue(fakeRepo.lastStreamMessage!!.contains("What next?"))
            assertEquals("What next?", vm.uiState.value.messages[0].content)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun stopStreamingPreservesPartialTokensAndMarksNotStreaming() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs)
        val gate = CompletableDeferred<Unit>()
        val fakeRepo = FakeAiRepository(
            streamFlowFactory = { _, _ ->
                flow {
                    emit("Partial ")
                    gate.await()
                    emit("never reached")
                }
            }
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = AiCoachViewModel(
                aiRepository = fakeRepo,
                settingsManager = settings,
                externalScope = scope
            )

            vm.sendMessage("Hello")
            assertTrue(vm.uiState.value.isStreaming)

            vm.stopStreaming()
            val state = vm.uiState.value
            assertFalse(state.isStreaming)
            assertEquals("Partial", state.messages.last().content)
        } finally {
            gate.complete(Unit)
            scope.cancel()
        }
    }

    @Test
    fun rateLimitErrorMarksAssistantBubbleAsErrorAndAllowsRetry() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs)
        var attempts = 0
        val fakeRepo = FakeAiRepository(
            streamFlowFactory = { _, _ ->
                flow {
                    attempts++
                    if (attempts == 1) {
                        throw AiException(AiErrorKind.RATE_LIMITED, retryAfterSeconds = 30)
                    }
                    emit("Retry succeeded")
                }
            }
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = AiCoachViewModel(
                aiRepository = fakeRepo,
                settingsManager = settings,
                externalScope = scope
            )

            vm.sendMessage("Ping")
            val errState = vm.uiState.value
            assertTrue(errState.messages.last().isError)
            assertEquals(AiErrorKind.RATE_LIMITED, errState.lastErrorKind)
            assertEquals(30, errState.lastRetryAfterSeconds)

            vm.retryLastError()
            val recoveredState = vm.uiState.value
            assertEquals(2, recoveredState.messages.size)
            assertFalse(recoveredState.messages.last().isError)
            assertEquals("Retry succeeded", recoveredState.messages.last().content)
        } finally {
            scope.cancel()
        }
    }

    private class FakeAiRepository(
        private val streamFlowFactory: (String, List<AiChatMessage>) -> Flow<String>
    ) : AiRepository {
        var lastStreamMessage: String? = null

        override suspend fun checkHealth(): Result<AiHealthStatus> =
            Result.success(AiHealthStatus(true, "ok", 0))

        override suspend fun registerDevice(forceRefresh: Boolean): Result<String> =
            Result.success("tok")

        override suspend fun sendMessage(message: String, history: List<AiChatMessage>): Result<String> =
            Result.success("ok")

        override fun streamMessage(message: String, history: List<AiChatMessage>): Flow<String> {
            lastStreamMessage = message
            return streamFlowFactory(message, history)
        }
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()
        override fun getAll(): MutableMap<String, *> = data.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? = (data[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? MutableSet<String>) ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearRequested = false
            private val removals = mutableSetOf<String>()
            override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
            override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
            override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
            override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
            override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
            override fun remove(key: String?) = apply { if (key != null) removals.add(key) }
            override fun clear() = apply { clearRequested = true }
            override fun commit(): Boolean { apply(); return true }
            override fun apply() {
                if (clearRequested) data.clear()
                removals.forEach { data.remove(it) }
                data.putAll(pending)
            }
        }
    }
}
