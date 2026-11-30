package com.nguyenbaolong.myapplication.feature.ai.data.repository

import android.content.SharedPreferences
import com.nguyenbaolong.myapplication.feature.ai.data.remote.ChatRequestPayload
import com.nguyenbaolong.myapplication.feature.ai.data.remote.LocalChatClient
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatMessage
import com.nguyenbaolong.myapplication.feature.ai.domain.AiChatRole
import com.nguyenbaolong.myapplication.feature.ai.domain.AiErrorKind
import com.nguyenbaolong.myapplication.feature.ai.domain.AiException
import com.nguyenbaolong.myapplication.feature.ai.domain.AiHealthStatus
import com.nguyenbaolong.myapplication.feature.settings.SettingsManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRepositoryImplTest {

    @Test
    fun sendMessageRegistersAutomaticallyAndPersistsDeviceToken() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs)
        val fakeClient = FakeLocalChatClient(
            registerTokens = ArrayDeque(listOf("device.tok1")),
            chatHandler = { _, token, req ->
                assertEquals("device.tok1", token)
                assertEquals("Xin chào", req.message)
                "Chào bạn!"
            }
        )
        val repo = AiRepositoryImpl(
            client = fakeClient,
            settingsManager = settings,
            serverBaseUrl = "http://10.0.2.2:8000",
            appKey = "secret-app-key"
        )

        val result = repo.sendMessage("Xin chào")

        assertTrue(result.isSuccess)
        assertEquals("Chào bạn!", result.getOrNull())
        assertEquals(1, fakeClient.registerCalls)
        assertEquals("secret-app-key", fakeClient.lastAppKey)
        assertEquals("device.tok1", settings.settings.value.aiDeviceToken)
        assertEquals("http://10.0.2.2:8000", settings.settings.value.aiTokenServerUrl)
    }

    @Test
    fun sendMessageRetriesOnceWhenServerReturns401Unauthorized() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs).apply {
            setAiDeviceToken("stale.token", "http://10.0.2.2:8000")
        }
        var chatAttempts = 0
        val fakeClient = FakeLocalChatClient(
            registerTokens = ArrayDeque(listOf("fresh.token")),
            chatHandler = { _, token, _ ->
                chatAttempts++
                if (token == "stale.token") {
                    throw AiException(AiErrorKind.UNAUTHORIZED)
                }
                "Recovered reply"
            }
        )
        val repo = AiRepositoryImpl(
            client = fakeClient,
            settingsManager = settings,
            serverBaseUrl = "http://10.0.2.2:8000"
        )

        val result = repo.sendMessage("Hello")

        assertTrue(result.isSuccess)
        assertEquals("Recovered reply", result.getOrNull())
        assertEquals(2, chatAttempts)
        assertEquals(1, fakeClient.registerCalls)
        assertEquals("fresh.token", settings.settings.value.aiDeviceToken)
    }

    @Test
    fun changingCompiledServerUrlInvalidatesPreviousTokenAutomatically() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs).apply {
            setAiDeviceToken("old.token", "http://old.example.com")
        }
        val fakeClient = FakeLocalChatClient(
            registerTokens = ArrayDeque(listOf("new.token")),
            chatHandler = { url, token, _ ->
                assertEquals("https://api.example.com", url)
                assertEquals("new.token", token)
                "ok"
            }
        )
        val repo = AiRepositoryImpl(
            client = fakeClient,
            settingsManager = settings,
            serverBaseUrl = "https://api.example.com/"
        )

        val result = repo.sendMessage("Hi")
        assertTrue(result.isSuccess)
        assertEquals(1, fakeClient.registerCalls)
        assertEquals("new.token", settings.settings.value.aiDeviceToken)
        assertEquals("https://api.example.com", settings.settings.value.aiTokenServerUrl)
    }

    @Test
    fun streamMessageClampsMessageAndHistoryToServerLimits() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs).apply {
            setAiDeviceToken("tok.ok", "http://10.0.2.2:8000")
        }
        var capturedRequest: ChatRequestPayload? = null
        val fakeClient = FakeLocalChatClient(
            streamHandler = { _, _, req ->
                capturedRequest = req
                flow {
                    emit("Part 1 ")
                    emit("Part 2")
                }
            }
        )
        val repo = AiRepositoryImpl(
            client = fakeClient,
            settingsManager = settings,
            serverBaseUrl = "http://10.0.2.2:8000",
            persona = "duy-pt"
        )

        val longHistory = (1..55).map { idx ->
            AiChatMessage(
                role = if (idx % 2 == 0) AiChatRole.ASSISTANT else AiChatRole.USER,
                content = "msg-$idx-" + "x".repeat(2500),
                isError = idx == 50 // should be filtered out
            )
        }
        val oversizedPrompt = "a".repeat(2500)

        val tokens = repo.streamMessage(oversizedPrompt, longHistory).toList()

        assertEquals(listOf("Part 1 ", "Part 2"), tokens)
        val req = capturedRequest!!
        assertEquals(AiRepositoryImpl.MAX_MSG_CHARS, req.message.length)
        assertEquals(AiRepositoryImpl.MAX_HISTORY_MESSAGES, req.history.size)
        assertTrue(req.history.all { it.content.length <= AiRepositoryImpl.MAX_MSG_CHARS })
        assertTrue(req.history.none { it.content.startsWith("msg-50-") })
        assertEquals("duy-pt", req.persona)
    }

    @Test
    fun callsFailFastWithDisabledErrorWhenServerToggleIsOff() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs).apply {
            setAiServerEnabled(false)
        }
        val fakeClient = FakeLocalChatClient()
        val repo = AiRepositoryImpl(fakeClient, settings)

        val healthRes = repo.checkHealth()
        val chatRes = repo.sendMessage("Hello")

        assertTrue(healthRes.isFailure)
        assertEquals(AiErrorKind.DISABLED, (healthRes.exceptionOrNull() as AiException).kind)
        assertTrue(chatRes.isFailure)
        assertEquals(AiErrorKind.DISABLED, (chatRes.exceptionOrNull() as AiException).kind)
        assertEquals(0, fakeClient.registerCalls)
    }

    @Test
    fun customServerBaseUrlInSettingsRoutesDynamicallyAndReRegistersToken() = runBlocking {
        val prefs = InMemorySharedPreferences()
        val settings = SettingsManager(prefs)
        val observedUrls = mutableListOf<String>()
        val fakeClient = FakeLocalChatClient(
            registerTokens = ArrayDeque(listOf("tok.default", "tok.lan", "tok.default2")),
            chatHandler = { url, token, _ ->
                observedUrls.add("$url|$token")
                "ok"
            }
        )
        val repo = AiRepositoryImpl(
            client = fakeClient,
            settingsManager = settings,
            serverBaseUrl = "http://10.0.2.2:8000"
        )

        // 1. Uses default URL initially
        assertTrue(repo.sendMessage("Ping 1").isSuccess)
        assertEquals("http://10.0.2.2:8000|tok.default", observedUrls.last())

        // 2. Switch Settings URL to LAN IP -> invalidates token & routes dynamically
        settings.setAiServerBaseUrl("http://192.168.1.99:8000/")
        assertEquals("", settings.settings.value.aiDeviceToken)
        assertTrue(repo.sendMessage("Ping 2").isSuccess)
        assertEquals("http://192.168.1.99:8000|tok.lan", observedUrls.last())
        assertEquals("http://192.168.1.99:8000", settings.settings.value.aiTokenServerUrl)

        // 3. Health check also uses the custom LAN IP
        assertTrue(repo.checkHealth().isSuccess)
        assertEquals("http://192.168.1.99:8000", fakeClient.lastHealthUrl)

        // 4. Reset back to default -> falls back to default URL and registers cleanly
        settings.resetAiServerBaseUrl()
        assertTrue(repo.sendMessage("Ping 3").isSuccess)
        assertEquals("http://10.0.2.2:8000|tok.default2", observedUrls.last())
        assertEquals(3, fakeClient.registerCalls)
    }

    private class FakeLocalChatClient(
        private val registerTokens: ArrayDeque<String> = ArrayDeque(listOf("tok.default")),
        private val chatHandler: suspend (String, String, ChatRequestPayload) -> String = { _, _, _ -> "ok" },
        private val streamHandler: (String, String, ChatRequestPayload) -> Flow<String> = { _, _, _ -> flow {} }
    ) : LocalChatClient {
        var registerCalls = 0
        var lastAppKey: String? = null
        var lastHealthUrl: String? = null

        override suspend fun checkHealth(baseUrl: String): AiHealthStatus {
            lastHealthUrl = baseUrl
            return AiHealthStatus(isHealthy = true, status = "ok", queueCount = 0)
        }

        override suspend fun register(baseUrl: String, appKey: String): String {
            registerCalls++
            lastAppKey = appKey
            return if (registerTokens.isNotEmpty()) registerTokens.removeFirst() else "tok.fallback"
        }

        override suspend fun chat(baseUrl: String, token: String, request: ChatRequestPayload): String =
            chatHandler(baseUrl, token, request)

        override fun chatStream(baseUrl: String, token: String, request: ChatRequestPayload): Flow<String> =
            streamHandler(baseUrl, token, request)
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
