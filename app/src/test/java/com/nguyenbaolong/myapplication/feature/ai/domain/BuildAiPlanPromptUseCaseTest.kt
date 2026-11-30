package com.nguyenbaolong.myapplication.feature.ai.domain

import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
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
            aiRepository = StubAiRepository(chatResult = Result.success(serverJson)),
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
            aiRepository = StubAiRepository(chatResult = Result.success(plainReply)),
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
            aiRepository = StubAiRepository(chatResult = Result.failure(AiException(AiErrorKind.NETWORK_ERROR))),
            isServerEnabled = { true }
        )
        val failedResult = offlineUseCase.generate("5K running")
        assertFalse(failedResult.isFromServer)
        assertEquals(AiErrorKind.NETWORK_ERROR, failedResult.fallbackReason)
        assertTrue(failedResult.plan.items.isNotEmpty())

        val disabledUseCase = BuildAiPlanPromptUseCase(
            aiRepository = StubAiRepository(chatResult = Result.success("should not run")),
            isServerEnabled = { false }
        )
        val disabledResult = disabledUseCase.generate("Deep work sprint")
        assertFalse(disabledResult.isFromServer)
        assertEquals(AiErrorKind.DISABLED, disabledResult.fallbackReason)
        assertTrue(disabledResult.plan.items.isNotEmpty())
    }

    @Test
    fun parsesCompactPipeLinesInEnglishAndVietnamese() {
        val enReply = """
            - T|MORNING|STUDY|Review Kotlin coroutines docs
            2. H|DAILY|FITNESS|Drink 2L of water
            H|MON,WED,FRI|FITNESS|Run 3km easy pace
            T|EVENING|PERSONAL|Write 3 daily reflections
        """.trimIndent()

        val enPlan = BuildAiPlanPromptUseCase.parseProposalPlanFromReply(enReply, "study & run")
        assertTrue(enPlan != null)
        assertEquals(4, enPlan!!.items.size)

        assertFalse(enPlan.items[0].isHabit)
        assertEquals(TimeOfDay.MORNING, enPlan.items[0].timeOfDay)
        assertEquals(ActivityCategory.STUDY, enPlan.items[0].category)

        assertTrue(enPlan.items[1].isHabit)
        assertEquals("DAILY", enPlan.items[1].frequencyType)
        assertEquals(7, enPlan.items[1].targetCompletionsPerWeek)

        assertTrue(enPlan.items[2].isHabit)
        assertEquals("SPECIFIC_DAYS", enPlan.items[2].frequencyType)
        assertEquals("1,3,5", enPlan.items[2].targetDays)
        assertEquals(3, enPlan.items[2].targetCompletionsPerWeek)

        assertEquals(TimeOfDay.EVENING, enPlan.items[3].timeOfDay)

        val viReply = """
            T|MORNING|FITNESS|Khởi động 5 phút trước khi chạy
            H|T2,T4,T6|FITNESS|Chạy bộ nhẹ 20 phút
        """.trimIndent()

        val viPlan = BuildAiPlanPromptUseCase.parseProposalPlanFromReply(viReply, "chạy bộ 5km")
        assertTrue(viPlan != null)
        assertEquals(2, viPlan!!.items.size)
        assertEquals("Khởi động 5 phút trước khi chạy", viPlan.items[0].title)
        assertEquals("SPECIFIC_DAYS", viPlan.items[1].frequencyType)
        assertEquals("1,3,5", viPlan.items[1].targetDays)
    }

    @Test
    fun streamsPartialItemsIncrementallyBeforeCompleted() = runBlocking {
        val chunks = listOf(
            "T|MORNING|STUDY|Rev",
            "iew Kotlin basics\nH|DAI",
            "LY|STUDY|Code 30 mins\n",
            "H|MON,WED,FRI|FITNESS|Stretch after desk work\n",
            "T|EVENING|PERSONAL|Plan tomorrow tasks"
        )
        val repo = StubAiRepository(
            streamFactory = {
                flow {
                    chunks.forEach { emit(it) }
                }
            }
        )
        val useCase = BuildAiPlanPromptUseCase(
            aiRepository = repo,
            isServerEnabled = { true }
        )

        val states = useCase.generateStream("Learn Kotlin", "en").toList()

        assertTrue(states.first() is AiPlanStreamState.Loading)

        val partials = states.filterIsInstance<AiPlanStreamState.Partial>()
        assertEquals(3, partials.size)
        assertEquals(1, partials[0].items.size)
        assertEquals(2, partials[1].items.size)
        assertEquals(3, partials[2].items.size)
        assertTrue(partials.all { it.isFromServer })

        val completed = states.last() as AiPlanStreamState.Completed
        assertTrue(completed.result.isFromServer)
        assertEquals(4, completed.result.plan.items.size)
        assertEquals("Plan tomorrow tasks", completed.result.plan.items[3].title)
    }

    @Test
    fun usesLruCacheOnRepeatedGoalAndRefreshesAfterTtl() = runBlocking {
        var fakeTimeMs = 1_000_000L
        var streamInvocations = 0

        val repo = StubAiRepository(
            streamFactory = {
                streamInvocations++
                flow {
                    emit("T|MORNING|FITNESS|Warm up 5 mins\n")
                    emit("H|DAILY|FITNESS|Jog 20 mins\n")
                }
            }
        )

        val useCase = BuildAiPlanPromptUseCase(
            aiRepository = repo,
            isServerEnabled = { true },
            nowMs = { fakeTimeMs }
        )

        val firstStates = useCase.generateStream("  5K   Run ", "en").toList()
        assertEquals(1, streamInvocations)
        assertTrue((firstStates.last() as AiPlanStreamState.Completed).result.isFromServer)

        // Normalized equivalent goal within 15-min TTL must hit cache without a network call.
        fakeTimeMs += 60_000L
        val cachedStates = useCase.generateStream("5k run", "en").toList()
        assertEquals(1, streamInvocations)
        assertEquals(1, cachedStates.size)
        val cachedCompleted = cachedStates.single() as AiPlanStreamState.Completed
        assertTrue(cachedCompleted.result.isFromServer)
        assertEquals(2, cachedCompleted.result.plan.items.size)

        // Advance past 15-min TTL -> triggers a fresh stream request.
        fakeTimeMs += BuildAiPlanPromptUseCase.CACHE_TTL_MS + 1_000L
        useCase.generateStream("5k run", "en").toList()
        assertEquals(2, streamInvocations)
    }

    @Test
    fun fallsBackToOfflinePlannerOnStreamTimeoutOrError() = runBlocking {
        val hangingRepo = StubAiRepository(
            streamFactory = {
                flow {
                    delay(400L)
                    emit("T|MORNING|WORK|Too late\n")
                }
            }
        )
        val timeoutUseCase = BuildAiPlanPromptUseCase(
            aiRepository = hangingRepo,
            isServerEnabled = { true },
            streamTimeoutMs = 50L
        )

        val timeoutStates = timeoutUseCase.generateStream("Deep work sprint", "en").toList()
        val timeoutCompleted = timeoutStates.last() as AiPlanStreamState.Completed
        assertFalse(timeoutCompleted.result.isFromServer)
        assertEquals(AiErrorKind.TIMEOUT, timeoutCompleted.result.fallbackReason)
        assertTrue(timeoutCompleted.result.plan.items.isNotEmpty())

        val errorRepo = StubAiRepository(
            streamFactory = {
                flow {
                    throw AiException(AiErrorKind.NETWORK_ERROR)
                }
            }
        )
        val errorUseCase = BuildAiPlanPromptUseCase(
            aiRepository = errorRepo,
            isServerEnabled = { true }
        )

        val errorStates = errorUseCase.generateStream("5K running", "en").toList()
        val errorCompleted = errorStates.last() as AiPlanStreamState.Completed
        assertFalse(errorCompleted.result.isFromServer)
        assertEquals(AiErrorKind.NETWORK_ERROR, errorCompleted.result.fallbackReason)
        assertTrue(errorCompleted.result.plan.items.isNotEmpty())
    }

    @Test
    fun fallsBackToLegacyJsonAndBulletsInsideStream() = runBlocking {
        val jsonRepo = StubAiRepository(
            streamFactory = {
                flow {
                    emit("""{"goalSummary":"Morning Study","items":[{"title":"Read docs","type":"task","category":"STUDY","timeOfDay":"MORNING"}]}""")
                }
            }
        )
        val jsonUseCase = BuildAiPlanPromptUseCase(
            aiRepository = jsonRepo,
            isServerEnabled = { true }
        )
        val jsonCompleted = jsonUseCase.generateStream("Study", "en").toList().last() as AiPlanStreamState.Completed
        assertTrue(jsonCompleted.result.isFromServer)
        assertEquals("Morning Study", jsonCompleted.result.plan.goalSummary)
        assertEquals(1, jsonCompleted.result.plan.items.size)

        val bulletRepo = StubAiRepository(
            streamFactory = {
                flow {
                    emit("1. Morning stretch 5 mins\n")
                    emit("2. Drink water daily\n")
                }
            }
        )
        val bulletUseCase = BuildAiPlanPromptUseCase(
            aiRepository = bulletRepo,
            isServerEnabled = { true }
        )
        val bulletCompleted = bulletUseCase.generateStream("Health", "en").toList().last() as AiPlanStreamState.Completed
        assertTrue(bulletCompleted.result.isFromServer)
        assertEquals(2, bulletCompleted.result.plan.items.size)
    }

    private class StubAiRepository(
        private val chatResult: Result<String> = Result.success(""),
        private val streamFactory: () -> Flow<String> = { emptyFlow() }
    ) : AiRepository {
        override suspend fun checkHealth(): Result<AiHealthStatus> =
            Result.success(AiHealthStatus(true, "ok", 0))

        override suspend fun registerDevice(forceRefresh: Boolean): Result<String> =
            Result.success("tok")

        override suspend fun sendMessage(message: String, history: List<AiChatMessage>): Result<String> =
            chatResult

        override fun streamMessage(message: String, history: List<AiChatMessage>): Flow<String> =
            streamFactory()
    }
}
