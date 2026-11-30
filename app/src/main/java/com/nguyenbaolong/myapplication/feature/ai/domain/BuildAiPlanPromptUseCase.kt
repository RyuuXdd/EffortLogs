package com.nguyenbaolong.myapplication.feature.ai.domain

import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.ai.data.remote.MiniJson
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.planner.domain.PlannerAiEngine
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalItem
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

data class AiPlanGenerationResult(
    val plan: ProposalPlan,
    val isFromServer: Boolean,
    val fallbackReason: AiErrorKind? = null
)

sealed interface AiPlanStreamState {
    data object Loading : AiPlanStreamState

    data class Partial(
        val goalSummary: String,
        val items: List<ProposalItem>,
        val isFromServer: Boolean = true
    ) : AiPlanStreamState

    data class Completed(val result: AiPlanGenerationResult) : AiPlanStreamState
}

/**
 * Generates an interactive [ProposalPlan] using the LocalChat AI backend when enabled,
 * supporting low-latency progressive SSE streaming via compact pipe-delimited lines,
 * an in-memory LRU cache, and graceful fallback to the offline [PlannerAiEngine].
 */
class BuildAiPlanPromptUseCase(
    private val aiRepository: AiRepository,
    private val isServerEnabled: () -> Boolean,
    private val streamTimeoutMs: Long = DEFAULT_STREAM_TIMEOUT_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {

    private data class CachedPlan(
        val plan: ProposalPlan,
        val cachedAtMs: Long
    )

    private val cacheLock = Any()
    private val planCache = object : LinkedHashMap<String, CachedPlan>(
        MAX_CACHE_ENTRIES + 1,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedPlan>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    /**
     * Streams a routine plan progressively as lines arrive from the LocalChat SSE endpoint.
     * Emits [AiPlanStreamState.Loading], zero or more [AiPlanStreamState.Partial] updates
     * as each item line completes, and a terminal [AiPlanStreamState.Completed].
     */
    fun generateStream(
        goalPrompt: String,
        languageCode: String = ""
    ): Flow<AiPlanStreamState> = flow {
        val cleaned = goalPrompt.trim()
        if (cleaned.isEmpty()) {
            emit(AiPlanStreamState.Completed(offlineFallback(cleaned, AiErrorKind.EMPTY_MESSAGE)))
            return@flow
        }

        if (!isServerEnabled()) {
            emit(AiPlanStreamState.Completed(offlineFallback(cleaned, AiErrorKind.DISABLED)))
            return@flow
        }

        val cacheKey = buildCacheKey(cleaned, languageCode)
        val cached = getCachedPlan(cacheKey)
        if (cached != null) {
            emit(
                AiPlanStreamState.Completed(
                    AiPlanGenerationResult(plan = cached, isFromServer = true)
                )
            )
            return@flow
        }

        emit(AiPlanStreamState.Loading)

        val prompt = buildPlanPrompt(cleaned, languageCode)
        val summary = formatGoalSummary(cleaned)
        val fullBuffer = StringBuilder()
        val lineBuffer = StringBuilder()
        val streamedItems = mutableListOf<ProposalItem>()
        val seenTitles = hashSetOf<String>()

        try {
            withTimeout(streamTimeoutMs) {
                aiRepository.streamMessage(message = prompt, history = emptyList()).collect { chunk ->
                    fullBuffer.append(chunk)
                    lineBuffer.append(chunk)

                    var newlineIdx = lineBuffer.indexOf('\n')
                    while (newlineIdx >= 0) {
                        val completedLine = lineBuffer.substring(0, newlineIdx)
                        lineBuffer.delete(0, newlineIdx + 1)

                        if (streamedItems.size < MAX_ITEMS) {
                            val parsedItem = parsePipeLine(completedLine)
                            if (parsedItem != null && seenTitles.add(parsedItem.title.lowercase())) {
                                streamedItems.add(parsedItem)
                                emit(
                                    AiPlanStreamState.Partial(
                                        goalSummary = summary,
                                        items = streamedItems.toList(),
                                        isFromServer = true
                                    )
                                )
                            }
                        }
                        newlineIdx = lineBuffer.indexOf('\n')
                    }
                }
            }

            // Flush trailing line if the stream finished without a final newline.
            if (lineBuffer.isNotEmpty() && streamedItems.size < MAX_ITEMS) {
                val trailingItem = parsePipeLine(lineBuffer.toString())
                if (trailingItem != null && seenTitles.add(trailingItem.title.lowercase())) {
                    streamedItems.add(trailingItem)
                }
            }

            val finalPlan = if (streamedItems.isNotEmpty()) {
                ProposalPlan(goalSummary = summary, items = streamedItems.toList())
            } else {
                parseProposalPlanFromReply(reply = fullBuffer.toString(), originalGoal = cleaned)
            }

            if (finalPlan != null) {
                putCachedPlan(cacheKey, finalPlan)
                emit(
                    AiPlanStreamState.Completed(
                        AiPlanGenerationResult(plan = finalPlan, isFromServer = true)
                    )
                )
            } else {
                emit(
                    AiPlanStreamState.Completed(
                        offlineFallback(cleaned, AiErrorKind.GENERATION_FAILED)
                    )
                )
            }
        } catch (_: TimeoutCancellationException) {
            if (streamedItems.size >= 2) {
                val partialPlan = ProposalPlan(goalSummary = summary, items = streamedItems.toList())
                putCachedPlan(cacheKey, partialPlan)
                emit(
                    AiPlanStreamState.Completed(
                        AiPlanGenerationResult(plan = partialPlan, isFromServer = true)
                    )
                )
            } else {
                emit(AiPlanStreamState.Completed(offlineFallback(cleaned, AiErrorKind.TIMEOUT)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AiException) {
            emit(AiPlanStreamState.Completed(offlineFallback(cleaned, e.kind)))
        } catch (_: Throwable) {
            emit(AiPlanStreamState.Completed(offlineFallback(cleaned, AiErrorKind.NETWORK_ERROR)))
        }
    }

    /**
     * Non-streaming plan generation kept for backward compatibility and callers expecting a single result.
     */
    suspend fun generate(
        goalPrompt: String,
        languageCode: String = ""
    ): AiPlanGenerationResult {
        val cleaned = goalPrompt.trim()
        if (cleaned.isEmpty()) {
            return offlineFallback(cleaned, AiErrorKind.EMPTY_MESSAGE)
        }

        if (!isServerEnabled()) {
            return offlineFallback(cleaned, AiErrorKind.DISABLED)
        }

        val cacheKey = buildCacheKey(cleaned, languageCode)
        val cached = getCachedPlan(cacheKey)
        if (cached != null) {
            return AiPlanGenerationResult(plan = cached, isFromServer = true)
        }

        val prompt = buildPlanPrompt(cleaned, languageCode)
        val result = aiRepository.sendMessage(message = prompt, history = emptyList())
        return result.fold(
            onSuccess = { reply ->
                val parsed = parseProposalPlanFromReply(reply = reply, originalGoal = cleaned)
                if (parsed != null) {
                    putCachedPlan(cacheKey, parsed)
                    AiPlanGenerationResult(plan = parsed, isFromServer = true)
                } else {
                    offlineFallback(cleaned, AiErrorKind.GENERATION_FAILED)
                }
            },
            onFailure = { err ->
                val kind = (err as? AiException)?.kind ?: AiErrorKind.NETWORK_ERROR
                offlineFallback(cleaned, kind)
            }
        )
    }

    private fun getCachedPlan(key: String): ProposalPlan? = synchronized(cacheLock) {
        val entry = planCache[key] ?: return null
        if (nowMs() - entry.cachedAtMs > CACHE_TTL_MS) {
            planCache.remove(key)
            return null
        }
        entry.plan.copy(items = entry.plan.items.map { it.copy(isSelected = true) })
    }

    private fun putCachedPlan(key: String, plan: ProposalPlan) = synchronized(cacheLock) {
        planCache[key] = CachedPlan(plan = plan, cachedAtMs = nowMs())
    }

    private fun offlineFallback(goal: String, reason: AiErrorKind): AiPlanGenerationResult {
        return AiPlanGenerationResult(
            plan = PlannerAiEngine.generatePlan(goal),
            isFromServer = false,
            fallbackReason = reason
        )
    }

    companion object {
        const val DEFAULT_STREAM_TIMEOUT_MS: Long = 25_000L
        const val MAX_CACHE_ENTRIES: Int = 16
        const val CACHE_TTL_MS: Long = 15L * 60L * 1000L
        private const val MAX_ITEMS: Int = 6
        private val WHITESPACE_REGEX = Regex("""\s+""")
        private val LIST_PREFIX_REGEX = Regex("""^\s*(?:[-*•]+|\d+[.)])\s*""")

        private fun buildCacheKey(goal: String, languageCode: String): String {
            val normLang = languageCode.trim().lowercase()
            val normGoal = goal.trim().lowercase().replace(WHITESPACE_REGEX, " ")
            return "$normLang::$normGoal"
        }

        private fun formatGoalSummary(goal: String): String {
            return goal.trim().replaceFirstChar { it.uppercase() }
        }

        fun buildPlanPrompt(goal: String, languageCode: String = ""): String {
            val safeGoal = goal.trim().take(240)
            val langDirective = when (languageCode.trim().lowercase()) {
                "vi" -> "in Vietnamese"
                "en" -> "in English"
                else -> "in the same language"
            }
            return """
                Goal: "$safeGoal". Reply ONLY 4 short lines $langDirective, no intro:
                T|MORNING|STUDY|Action title
                H|DAILY|FITNESS|Habit title
                Type:T/H. Time:MORNING/AFTERNOON/EVENING/DAILY/MON,WED,FRI. Cat:STUDY/FITNESS/WORK/PERSONAL/OTHER.
            """.trimIndent()
        }

        /**
         * Parses a single compact pipe-delimited line:
         * `T|MORNING|STUDY|Action title` or `H|DAILY|FITNESS|Habit title` or `H|MON,WED,FRI|FITNESS|Habit title`.
         */
        fun parsePipeLine(rawLine: String): ProposalItem? {
            val cleanedLine = rawLine
                .trim()
                .replace(LIST_PREFIX_REGEX, "")
                .trim('`', ' ')
            if (cleanedLine.isEmpty() || !cleanedLine.contains('|')) return null

            val parts = cleanedLine.split('|', limit = 4)
            if (parts.size < 4) return null

            val typeToken = parts[0].trim().uppercase()
            val isHabit = when (typeToken) {
                "H", "HABIT" -> true
                "T", "TASK" -> false
                else -> return null
            }

            val scheduleToken = parts[1].trim().uppercase()
            val categoryToken = parts[2].trim().uppercase()
            val title = parts[3]
                .trim()
                .trim('"', '\'', '`')
                .replace("**", "")
                .replace("__", "")
                .trim()
                .trimEnd('.', ';')

            if (title.length < 3) return null
            if (title.equals("Action title", ignoreCase = true) ||
                title.equals("Habit title", ignoreCase = true)
            ) {
                return null
            }

            val category = parseCategory(categoryToken, title)

            return if (isHabit) {
                val specificDays = parseDaysToken(scheduleToken)
                val frequencyType = if (specificDays.isNotEmpty() && specificDays.size < 7) {
                    "SPECIFIC_DAYS"
                } else {
                    "DAILY"
                }
                val targetDays = if (frequencyType == "SPECIFIC_DAYS") {
                    specificDays.joinToString(",")
                } else {
                    ""
                }
                val targetPerWeek = if (frequencyType == "SPECIFIC_DAYS") specificDays.size else 7
                ProposalItem(
                    title = title.take(120),
                    category = category,
                    isHabit = true,
                    timeOfDay = null,
                    frequencyType = frequencyType,
                    targetDays = targetDays,
                    targetCompletionsPerWeek = targetPerWeek,
                    isSelected = true
                )
            } else {
                ProposalItem(
                    title = title.take(120),
                    category = category,
                    isHabit = false,
                    timeOfDay = parseTimeOfDay(scheduleToken),
                    frequencyType = "DAILY",
                    targetDays = "",
                    targetCompletionsPerWeek = 7,
                    isSelected = true
                )
            }
        }

        /**
         * 3-tier parser supporting:
         * 1. Compact pipe-delimited lines (`T|MORNING|STUDY|Title`).
         * 2. Legacy JSON schema (`{"goalSummary": ..., "items": [...]}`).
         * 3. Plain-text numbered or bulleted lists fallback.
         */
        @Suppress("UNCHECKED_CAST")
        fun parseProposalPlanFromReply(reply: String, originalGoal: String): ProposalPlan? {
            // Tier 1: Compact pipe-delimited lines
            val pipeItems = reply.lines()
                .mapNotNull { parsePipeLine(it) }
                .distinctBy { it.title.lowercase() }
                .take(MAX_ITEMS)
            if (pipeItems.isNotEmpty()) {
                return ProposalPlan(
                    goalSummary = formatGoalSummary(originalGoal),
                    items = pipeItems
                )
            }

            // Tier 2: Legacy JSON schema
            val jsonObj = MiniJson.extractFirstJsonObject(reply)
            if (jsonObj != null) {
                val rawItems = jsonObj["items"] as? List<*>
                if (!rawItems.isNullOrEmpty()) {
                    val items = rawItems.mapNotNull { entry ->
                        (entry as? Map<*, *>)?.let { mapToProposalItem(it) }
                    }.take(MAX_ITEMS)

                    if (items.isNotEmpty()) {
                        val summary = (jsonObj["goalSummary"] as? String)
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: formatGoalSummary(originalGoal)
                        return ProposalPlan(goalSummary = summary, items = items)
                    }
                }
            }

            // Tier 3: Bullet / numbered lines fallback
            val lineItems = parseBulletListFallback(reply)
            if (lineItems.isNotEmpty()) {
                return ProposalPlan(
                    goalSummary = formatGoalSummary(originalGoal),
                    items = lineItems
                )
            }
            return null
        }

        private fun parseDaysToken(scheduleToken: String): List<Int> {
            if (scheduleToken.isEmpty() || scheduleToken == "DAILY" || scheduleToken == "EVERYDAY") {
                return emptyList()
            }
            return scheduleToken
                .split(',', '/', ';', ' ')
                .mapNotNull { raw ->
                    when (raw.trim().uppercase()) {
                        "1", "MON", "MONDAY", "T2" -> 1
                        "2", "TUE", "TUES", "TUESDAY", "T3" -> 2
                        "3", "WED", "WEDNESDAY", "T4" -> 3
                        "4", "THU", "THUR", "THURSDAY", "T5" -> 4
                        "5", "FRI", "FRIDAY", "T6" -> 5
                        "6", "SAT", "SATURDAY", "T7" -> 6
                        "7", "SUN", "SUNDAY", "CN" -> 7
                        else -> null
                    }
                }
                .distinct()
                .sorted()
        }

        private fun mapToProposalItem(raw: Map<*, *>): ProposalItem? {
            val title = (raw["title"] as? String)?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val typeStr = (raw["type"] as? String)?.trim()?.lowercase()
            val isHabit = when {
                raw["isHabit"] is Boolean -> raw["isHabit"] as Boolean
                typeStr == "habit" -> true
                else -> false
            }

            val category = parseCategory(raw["category"] as? String, title)
            val timeOfDay = if (isHabit) null else parseTimeOfDay(raw["timeOfDay"] as? String)

            val rawDays = parseDaysToken((raw["targetDays"] as? String).orEmpty())
            val rawFreq = (raw["frequencyType"] as? String)?.trim()?.uppercase()
            val frequencyType = if (isHabit && rawFreq == "SPECIFIC_DAYS" && rawDays.isNotEmpty()) {
                "SPECIFIC_DAYS"
            } else {
                "DAILY"
            }
            val targetDays = if (frequencyType == "SPECIFIC_DAYS") rawDays.joinToString(",") else ""
            val targetPerWeek = when {
                frequencyType == "SPECIFIC_DAYS" && rawDays.isNotEmpty() -> rawDays.size
                raw["targetCompletionsPerWeek"] is Number ->
                    (raw["targetCompletionsPerWeek"] as Number).toInt().coerceIn(1, 7)
                else -> 7
            }

            return ProposalItem(
                title = title.take(120),
                category = category,
                isHabit = isHabit,
                timeOfDay = timeOfDay,
                frequencyType = frequencyType,
                targetDays = targetDays,
                targetCompletionsPerWeek = targetPerWeek,
                isSelected = true
            )
        }

        private fun parseBulletListFallback(reply: String): List<ProposalItem> {
            val bulletRegex = Regex("""^\s*(?:[-*•]+|\d+[.)])\s+(.+)$""")
            val items = mutableListOf<ProposalItem>()

            for (rawLine in reply.lines()) {
                val match = bulletRegex.find(rawLine) ?: continue
                val cleanedTitle = match.groupValues[1]
                    .replace("**", "")
                    .replace("__", "")
                    .trim()
                    .trimEnd('.', ';')
                if (cleanedTitle.length < 4) continue

                val lower = cleanedTitle.lowercase()
                val isHabit = lower.contains("daily") ||
                    lower.contains("every day") ||
                    lower.contains("habit") ||
                    lower.contains("mỗi ngày") ||
                    lower.contains("hằng ngày") ||
                    lower.contains("hàng ngày") ||
                    lower.contains("thói quen")

                val timeOfDay = when {
                    isHabit -> null
                    lower.contains("morning") || lower.contains("sáng") -> TimeOfDay.MORNING
                    lower.contains("afternoon") || lower.contains("chiều") -> TimeOfDay.AFTERNOON
                    lower.contains("evening") || lower.contains("night") || lower.contains("tối") -> TimeOfDay.EVENING
                    else -> TimeOfDay.MORNING
                }

                items.add(
                    ProposalItem(
                        title = cleanedTitle.take(120),
                        category = parseCategory(null, cleanedTitle),
                        isHabit = isHabit,
                        timeOfDay = timeOfDay,
                        frequencyType = "DAILY",
                        targetDays = "",
                        targetCompletionsPerWeek = 7,
                        isSelected = true
                    )
                )
                if (items.size >= 5) break
            }
            return items
        }

        private fun parseCategory(raw: String?, title: String): ActivityCategory {
            val explicit = raw?.trim()?.uppercase()?.let { name ->
                ActivityCategory.entries.firstOrNull { it.name == name }
            }
            if (explicit != null) return explicit

            val lower = title.lowercase()
            return when {
                lower.contains("run") || lower.contains("gym") || lower.contains("workout") ||
                    lower.contains("chạy") || lower.contains("tập") || lower.contains("stretch") -> ActivityCategory.FITNESS
                lower.contains("study") || lower.contains("read") || lower.contains("learn") ||
                    lower.contains("học") || lower.contains("đọc") || lower.contains("kotlin") -> ActivityCategory.STUDY
                lower.contains("work") || lower.contains("code") || lower.contains("project") ||
                    lower.contains("làm việc") || lower.contains("dự án") -> ActivityCategory.WORK
                lower.contains("sleep") || lower.contains("meditat") || lower.contains("water") ||
                    lower.contains("ngủ") || lower.contains("thiền") || lower.contains("nước") -> ActivityCategory.PERSONAL
                else -> ActivityCategory.OTHER
            }
        }

        private fun parseTimeOfDay(raw: String?): TimeOfDay? {
            return when (raw?.trim()?.uppercase()) {
                "MORNING", "SÁNG" -> TimeOfDay.MORNING
                "AFTERNOON", "CHIỀU" -> TimeOfDay.AFTERNOON
                "EVENING", "NIGHT", "TỐI" -> TimeOfDay.EVENING
                else -> null
            }
        }
    }
}
