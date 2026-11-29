package com.nguyenbaolong.myapplication.feature.ai.domain

import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.ai.data.remote.MiniJson
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import com.nguyenbaolong.myapplication.feature.planner.domain.PlannerAiEngine
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalItem
import com.nguyenbaolong.myapplication.feature.planner.domain.ProposalPlan

data class AiPlanGenerationResult(
    val plan: ProposalPlan,
    val isFromServer: Boolean,
    val fallbackReason: AiErrorKind? = null
)

/**
 * Generates an interactive [ProposalPlan] using the LocalChat AI backend when enabled,
 * and falls back gracefully to the offline [PlannerAiEngine] if disabled, offline,
 * or if the local model returns an unparseable answer.
 */
class BuildAiPlanPromptUseCase(
    private val aiRepository: AiRepository,
    private val isServerEnabled: () -> Boolean
) {

    suspend fun generate(goalPrompt: String): AiPlanGenerationResult {
        val cleaned = goalPrompt.trim()
        if (cleaned.isEmpty()) {
            return AiPlanGenerationResult(
                plan = PlannerAiEngine.generatePlan(cleaned),
                isFromServer = false,
                fallbackReason = AiErrorKind.EMPTY_MESSAGE
            )
        }

        if (!isServerEnabled()) {
            return AiPlanGenerationResult(
                plan = PlannerAiEngine.generatePlan(cleaned),
                isFromServer = false,
                fallbackReason = AiErrorKind.DISABLED
            )
        }

        val prompt = buildPlanPrompt(cleaned)
        val result = aiRepository.sendMessage(message = prompt, history = emptyList())
        return result.fold(
            onSuccess = { reply ->
                val parsed = parseProposalPlanFromReply(reply = reply, originalGoal = cleaned)
                if (parsed != null) {
                    AiPlanGenerationResult(plan = parsed, isFromServer = true)
                } else {
                    AiPlanGenerationResult(
                        plan = PlannerAiEngine.generatePlan(cleaned),
                        isFromServer = false,
                        fallbackReason = AiErrorKind.GENERATION_FAILED
                    )
                }
            },
            onFailure = { err ->
                val kind = (err as? AiException)?.kind ?: AiErrorKind.NETWORK_ERROR
                AiPlanGenerationResult(
                    plan = PlannerAiEngine.generatePlan(cleaned),
                    isFromServer = false,
                    fallbackReason = kind
                )
            }
        )
    }

    companion object {
        fun buildPlanPrompt(goal: String): String {
            val safeGoal = goal.trim().take(400)
            return """
                Create a realistic daily productivity plan for this goal: "$safeGoal".
                Reply ONLY with valid JSON using this exact schema (3 to 5 items, mix tasks and habits):
                {"goalSummary":"short title","items":[{"title":"actionable step","type":"task","category":"STUDY","timeOfDay":"MORNING","frequencyType":"DAILY","targetDays":"","targetCompletionsPerWeek":7}]}
                Allowed type: "task" or "habit".
                Allowed category: "STUDY", "FITNESS", "WORK", "PERSONAL", "OTHER".
                Allowed timeOfDay (tasks only): "MORNING", "AFTERNOON", "EVENING", or null.
                For habits, frequencyType is "DAILY" or "SPECIFIC_DAYS" (targetDays like "1,3,5" for Mon/Wed/Fri), targetCompletionsPerWeek is 1..7.
                Match the language of the goal.
            """.trimIndent()
        }

        @Suppress("UNCHECKED_CAST")
        fun parseProposalPlanFromReply(reply: String, originalGoal: String): ProposalPlan? {
            val jsonObj = MiniJson.extractFirstJsonObject(reply)
            if (jsonObj != null) {
                val rawItems = jsonObj["items"] as? List<*>
                if (!rawItems.isNullOrEmpty()) {
                    val items = rawItems.mapNotNull { entry ->
                        (entry as? Map<*, *>)?.let { mapToProposalItem(it) }
                    }.take(6)

                    if (items.isNotEmpty()) {
                        val summary = (jsonObj["goalSummary"] as? String)
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() }
                            ?: originalGoal.trim().replaceFirstChar { it.uppercase() }
                        return ProposalPlan(goalSummary = summary, items = items)
                    }
                }
            }

            // Secondary parser: extract bullet / numbered lines if a small local model skips JSON
            val lineItems = parseBulletListFallback(reply)
            if (lineItems.isNotEmpty()) {
                return ProposalPlan(
                    goalSummary = originalGoal.trim().replaceFirstChar { it.uppercase() },
                    items = lineItems
                )
            }
            return null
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

            val rawDays = (raw["targetDays"] as? String).orEmpty()
                .split(",")
                .mapNotNull { it.trim().toIntOrNull()?.takeIf { d -> d in 1..7 } }
                .distinct()
                .sorted()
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
                "MORNING" -> TimeOfDay.MORNING
                "AFTERNOON" -> TimeOfDay.AFTERNOON
                "EVENING" -> TimeOfDay.EVENING
                else -> null
            }
        }
    }
}
