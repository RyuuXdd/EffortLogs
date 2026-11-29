package com.nguyenbaolong.myapplication.feature.ai.domain

import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildAiPlanPromptUseCaseTest {

    @Test
    fun parsesValidJsonPlanFromServerResponse() = runBlocking {
        val serverJson = """
            ```json
            {
              "goalSummary": "Lộ trình chạy 5km buổi sáng",
              "items": [
                {
                  "title": "Khởi động khớp 5 phút",
                  "type": "task",
                  "category": "FITNESS",
                  "timeOfDay": "MORNING"
                },
                {
                  "title": "Chạy bộ 25 phút nhịp nhẹ",
                  "type": "habit",
                  "category": "FITNESS",
                  "frequencyType": "SPECIFIC_DAYS",
                  "targetDays": "1,3,5",
                  "targetCompletionsPerWeek": 3
                }
              ]
            }
            ```
        """.trimIndent()

        val useCase = BuildAiPlanPromptUseCase(
            aiRepository = StubAiRepository(Result.success(serverJson)),
            isServerEnabled = { true }
        )

        val result = useCase.generate("Chạy 5km")

        assertTrue(result.isFromServer)
        assertEquals("Lộ trình chạy 5km buổi sáng", result.plan.goalSummary)
        assertEquals(2, result.plan.items.size)
        assertFalse(result.plan.items[0].isHabit)
        assertEquals(TimeOfDay.MORNING, result.plan.items[0].timeOfDay)
        assertEquals(ActivityCategory.FITNESS, result.plan.items[0].category)

        assertTrue(result.plan.items[1].isHabit)
        assertEquals("SPECIFIC_DAYS", result.plan.items[1].frequencyType)
        assertEquals("1,3,5", result.plan.items[1].targetDays)
        assertEquals(3, result.plan.items[1].targetCompletionsPerWeek)
    }

    @Test
    fun parsesNumberedListWhenLocalModelDoesNotEmitJson() = runBlocking {
        val plainReply = """
            Sure, here is a simple routine:
            1. Review Kotlin notes this morning
            2. Practice coding 30 mins daily
            3. Stretch before sleep in the evening
        """.trimIndent()

        val useCase = BuildAiPlanPromptUseCase(
            aiRepository = StubAiRepository(Result.success(plainReply)),
            isServerEnabled = { true }
        )

        val result = useCase.generate("Learn Kotlin")

        assertTrue(result.isFromServer)
        assertEquals(3, result.plan.items.size)
        assertEquals(ActivityCategory.STUDY, result.plan.items[0].category)
        assertFalse(result.plan.items[0].isHabit)
        assertTrue(result.plan.items[1].isHabit)
        assertEquals(TimeOfDay.EVENING, result.plan.items[2].timeOfDay)
    }

    @Test
    fun fallsBackToOfflinePlannerWhenServerFailsOrIsDisabled() = runBlocking {
        val offlineUseCase = BuildAiPlanPromptUseCase(
            aiRepository = StubAiRepository(Result.failure(AiException(AiErrorKind.NETWORK_ERROR))),
            isServerEnabled = { true }
        )
        val failedResult = offlineUseCase.generate("5K running")
        assertFalse(failedResult.isFromServer)
        assertEquals(AiErrorKind.NETWORK_ERROR, failedResult.fallbackReason)
        assertTrue(failedResult.plan.items.isNotEmpty())

        val disabledUseCase = BuildAiPlanPromptUseCase(
            aiRepository = StubAiRepository(Result.success("should not run")),
            isServerEnabled = { false }
        )
        val disabledResult = disabledUseCase.generate("Deep work sprint")
        assertFalse(disabledResult.isFromServer)
        assertEquals(AiErrorKind.DISABLED, disabledResult.fallbackReason)
        assertTrue(disabledResult.plan.items.isNotEmpty())
    }

    private class StubAiRepository(
        private val chatResult: Result<String>
    ) : AiRepository {
        override suspend fun checkHealth(): Result<AiHealthStatus> =
            Result.success(AiHealthStatus(true, "ok", 0))
        override suspend fun registerDevice(forceRefresh: Boolean): Result<String> =
            Result.success("tok")
        override suspend fun sendMessage(message: String, history: List<AiChatMessage>): Result<String> =
            chatResult
        override fun streamMessage(message: String, history: List<AiChatMessage>): Flow<String> =
            emptyFlow()
    }
}
