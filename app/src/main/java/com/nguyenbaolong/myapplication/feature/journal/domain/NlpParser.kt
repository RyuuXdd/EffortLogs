package com.nguyenbaolong.myapplication.feature.journal.domain

import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import java.time.LocalDate
import java.util.Locale

data class NlpResult(
    val rawInput: String,
    val detectedAction: String,
    val category: ActivityCategory,
    val durationMinutes: Int?,
    val activityDate: LocalDate,
    val timeOfDay: TimeOfDay?
)

/**
 * 100% offline rule-based NLP parser supporting both English and Vietnamese effort descriptions.
 * Extracts normalized action title, category, duration in minutes, activity date, and time of day.
 */
class NlpParser(
    private val clock: () -> LocalDate = { LocalDate.now() }
) {

    private val numberWordsMap = mapOf(
        "one" to 1,
        "two" to 2,
        "three" to 3,
        "four" to 4,
        "five" to 5,
        "six" to 6,
        "seven" to 7,
        "eight" to 8,
        "nine" to 9,
        "ten" to 10,
        "fifteen" to 15,
        "twenty" to 20,
        "twenty-five" to 25,
        "twenty five" to 25,
        "thirty" to 30,
        "forty" to 40,
        "forty-five" to 45,
        "forty five" to 45,
        "fifty" to 50
    )

    private val viHourWordsMap = mapOf(
        "một" to 1,
        "mot" to 1,
        "hai" to 2,
        "ba" to 3,
        "bốn" to 4,
        "bon" to 4,
        "năm" to 5,
        "nam" to 5
    )

    fun parse(input: String, baseDate: LocalDate = clock()): NlpResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return NlpResult(
                rawInput = "",
                detectedAction = "Activity",
                category = ActivityCategory.OTHER,
                durationMinutes = null,
                activityDate = baseDate,
                timeOfDay = null
            )
        }

        val (date, timeOfDay, dateRegexMatches) = extractDateAndTimeOfDay(trimmed, baseDate)
        val (duration, durationRegexMatches) = extractDuration(trimmed)
        val category = KeywordDictionary.detectCategory(trimmed)

        // Clean action by removing parsed date/time & duration phrases (case-insensitively)
        var action = trimmed
        for (phrase in (dateRegexMatches + durationRegexMatches).sortedByDescending { it.length }) {
            if (phrase.isNotBlank()) {
                action = action.replace(
                    Regex(Regex.escape(phrase), RegexOption.IGNORE_CASE),
                    " "
                )
            }
        }
        // Remove trailing or leading English & Vietnamese prepositions
        action = action.replace(
            Regex("""(?<![\p{L}\p{N}])(for|in|at|during|trong|khoảng|khoang|lúc|luc|vào|vao)\s*$""", RegexOption.IGNORE_CASE),
            ""
        )
        action = action.replace(
            Regex("""^\s*(for|in|at|trong|khoảng|khoang|lúc|luc|vào|vao)(?![\p{L}\p{N}])\s*""", RegexOption.IGNORE_CASE),
            ""
        )
        action = action.replace(Regex("""\s+"""), " ").trim()

        action = if (action.isBlank()) {
            trimmed
        } else {
            action.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
        }

        return NlpResult(
            rawInput = trimmed,
            detectedAction = action,
            category = category,
            durationMinutes = duration,
            activityDate = date,
            timeOfDay = timeOfDay
        )
    }

    private fun extractDateAndTimeOfDay(
        text: String,
        baseDate: LocalDate
    ): Triple<LocalDate, TimeOfDay?, List<String>> {
        val lower = text.lowercase()
        val matchedPhrases = mutableListOf<String>()
        var date = baseDate
        var timeOfDay: TimeOfDay? = null

        val yesterdayRegex = Regex("""(?<![\p{L}\p{N}])(yesterday|hôm qua|hom qua)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
        yesterdayRegex.find(lower)?.let {
            date = baseDate.minusDays(1)
            matchedPhrases.add(it.value)
        }

        val morningRegex = Regex(
            """(?<![\p{L}\p{N}])(this morning|in the morning|morning|buổi sáng|buoi sang|sáng nay|sang nay|sáng)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )
        val afternoonRegex = Regex(
            """(?<![\p{L}\p{N}])(this afternoon|in the afternoon|afternoon|buổi chiều|buoi chieu|chiều nay|chieu nay|buổi trưa|buoi trua|trưa nay|trua nay|chiều|trưa)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )
        val eveningRegex = Regex(
            """(?<![\p{L}\p{N}])(this evening|in the evening|evening|tonight|buổi tối|buoi toi|tối nay|toi nay|đêm nay|dem nay|tối|khuya|đêm)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )

        val morningMatch = morningRegex.find(lower)
        val afternoonMatch = afternoonRegex.find(lower)
        val eveningMatch = eveningRegex.find(lower)

        when {
            morningMatch != null -> {
                timeOfDay = TimeOfDay.MORNING
                if (morningMatch.value != "morning") {
                    matchedPhrases.add(morningMatch.value)
                }
            }
            afternoonMatch != null -> {
                timeOfDay = TimeOfDay.AFTERNOON
                if (afternoonMatch.value != "afternoon") {
                    matchedPhrases.add(afternoonMatch.value)
                }
            }
            eveningMatch != null -> {
                timeOfDay = TimeOfDay.EVENING
                if (eveningMatch.value != "evening") {
                    matchedPhrases.add(eveningMatch.value)
                }
            }
        }

        return Triple(date, timeOfDay, matchedPhrases)
    }

    private fun extractDuration(text: String): Pair<Int?, List<String>> {
        val lower = text.lowercase()
        val matchedPhrases = mutableListOf<String>()

        // 1. Half-hour idioms: "half an hour", "half hour", "nửa tiếng", "nửa giờ"
        val halfHourRegex = Regex(
            """(?<![\p{L}\p{N}])(?:(?:for|trong|khoảng|khoang)\s+)?(half\s+an?\s+hour|half\s+hour|nửa\s+tiếng|nua\s+tieng|nửa\s+giờ|nua\s+gio)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )
        halfHourRegex.find(lower)?.let {
            matchedPhrases.add(it.value)
            return Pair(30, matchedPhrases)
        }

        // 2. Vietnamese "X tiếng rưỡi" / "X giờ rưỡi" (e.g., "1 tiếng rưỡi" -> 90m, "2 giờ rưỡi" -> 150m)
        val viHalfPlusRegex = Regex(
            """(?<![\p{L}\p{N}])(?:(?:trong|khoảng|khoang)\s+)?(\d+)\s*(?:tiếng|tieng|giờ|gio)\s*(?:rưỡi|ruoi)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )
        viHalfPlusRegex.find(lower)?.let { match ->
            val hours = match.groupValues[1].toIntOrNull() ?: 0
            val total = hours * 60 + 30
            if (hours > 0 && total in 1..1440) {
                matchedPhrases.add(match.value)
                return Pair(total, matchedPhrases)
            }
        }

        // 2b. Vietnamese word hours + rưỡi ("một tiếng rưỡi" -> 90m)
        for ((word, num) in viHourWordsMap) {
            val wordHalfRegex = Regex(
                """(?<![\p{L}\p{N}])(?:(?:trong|khoảng|khoang)\s+)?$word\s*(?:tiếng|tieng|giờ|gio)\s*(?:rưỡi|ruoi)(?![\p{L}\p{N}])""",
                RegexOption.IGNORE_CASE
            )
            wordHalfRegex.find(lower)?.let { match ->
                val total = num * 60 + 30
                if (total in 1..1440) {
                    matchedPhrases.add(match.value)
                    return Pair(total, matchedPhrases)
                }
            }
        }

        // 3. Combined: "1 hour 30 minutes", "1 giờ 30 phút", "1 tiếng 30p", "1h30", "1h30p"
        val combinedRegex = Regex(
            """(?<![\p{L}\p{N}])(?:(?:for|trong|khoảng|khoang)\s+)?(\d+)\s*(?:hours?|hrs?|tiếng|tieng|giờ|gio|h)\s*(?:and\s*)?(\d+)\s*(?:minutes?|mins?|phút|phut|m|p)?(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )
        combinedRegex.find(lower)?.let { match ->
            val hours = match.groupValues[1].toIntOrNull() ?: 0
            val minutes = match.groupValues[2].toIntOrNull() ?: 0
            val total = hours * 60 + minutes
            if (total in 1..1440) {
                matchedPhrases.add(match.value)
                return Pair(total, matchedPhrases)
            }
        }

        // 4. "an hour" / "a hour" / "một tiếng" / "một giờ"
        val anHourRegex = Regex(
            """(?<![\p{L}\p{N}])(?:(?:for|trong|khoảng|khoang)\s+)?(an?\s+hour|một\s+tiếng|mot\s+tieng|một\s+giờ|mot\s+gio)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )
        anHourRegex.find(lower)?.let {
            matchedPhrases.add(it.value)
            return Pair(60, matchedPhrases)
        }

        // 5. Decimal or integer hours: "1.5 hours", "2 hours", "2 tiếng", "1.5 giờ", "2h"
        val hoursRegex = Regex(
            """(?<![\p{L}\p{N}])(?:(?:for|trong|khoảng|khoang)\s+)?(\d+(?:\.\d+)?)\s*(?:hours?|hrs?|tiếng|tieng|giờ|gio|h)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )
        hoursRegex.find(lower)?.let { match ->
            val hoursVal = match.groupValues[1].toDoubleOrNull()
            if (hoursVal != null && hoursVal > 0) {
                val totalMinutes = (hoursVal * 60).toInt()
                if (totalMinutes in 1..1440) {
                    matchedPhrases.add(match.value)
                    return Pair(totalMinutes, matchedPhrases)
                }
            }
        }

        // 6. Minutes: "30 minutes", "45 mins", "30 phút", "45p", "20 phut", "15m"
        val minutesRegex = Regex(
            """(?<![\p{L}\p{N}])(?:(?:for|trong|khoảng|khoang)\s+)?(\d+)\s*(?:minutes?|mins?|phút|phut|m|p)(?![\p{L}\p{N}])""",
            RegexOption.IGNORE_CASE
        )
        minutesRegex.find(lower)?.let { match ->
            val minutesVal = match.groupValues[1].toIntOrNull()
            if (minutesVal != null && minutesVal in 1..1440) {
                matchedPhrases.add(match.value)
                return Pair(minutesVal, matchedPhrases)
            }
        }

        // 7. English number words: "thirty minutes", "two hours", "fifteen minutes", "one hour"
        for ((word, num) in numberWordsMap) {
            val wordMinutesRegex = Regex("""(?<![\p{L}\p{N}])(?:for\s+)?$word\s*(?:minutes?|mins?)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
            wordMinutesRegex.find(lower)?.let { match ->
                matchedPhrases.add(match.value)
                return Pair(num, matchedPhrases)
            }

            val wordHoursRegex = Regex("""(?<![\p{L}\p{N}])(?:for\s+)?$word\s*(?:hours?|hrs?)(?![\p{L}\p{N}])""", RegexOption.IGNORE_CASE)
            wordHoursRegex.find(lower)?.let { match ->
                val total = num * 60
                if (total in 1..1440) {
                    matchedPhrases.add(match.value)
                    return Pair(total, matchedPhrases)
                }
            }
        }

        return Pair(null, emptyList())
    }
}
