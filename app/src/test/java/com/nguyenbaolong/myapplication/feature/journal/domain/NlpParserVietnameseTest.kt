package com.nguyenbaolong.myapplication.feature.journal.domain

import com.nguyenbaolong.myapplication.core.utils.TimeOfDay
import com.nguyenbaolong.myapplication.feature.journal.data.local.ActivityCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class NlpParserVietnameseTest {

    private val baseDate = LocalDate.of(2026, 11, 29)
    private val parser = NlpParser(clock = { baseDate })

    @Test
    fun parsesVietnameseFitnessWithDurationAndAfternoon() {
        val result = parser.parse("Chạy bộ 30 phút chiều nay", baseDate)

        assertEquals(ActivityCategory.FITNESS, result.category)
        assertEquals(30, result.durationMinutes)
        assertEquals(TimeOfDay.AFTERNOON, result.timeOfDay)
        assertEquals(baseDate, result.activityDate)
        assertEquals("Chạy bộ", result.detectedAction)
    }

    @Test
    fun parsesVietnameseStudyWithCompactMinutesAndMorning() {
        val result = parser.parse("Học tiếng Anh 45p sáng nay", baseDate)

        assertEquals(ActivityCategory.STUDY, result.category)
        assertEquals(45, result.durationMinutes)
        assertEquals(TimeOfDay.MORNING, result.timeOfDay)
        assertEquals(baseDate, result.activityDate)
        assertEquals("Học tiếng Anh", result.detectedAction)
    }

    @Test
    fun parsesVietnameseTiengRuoiAndHalfHourIdioms() {
        val r1 = parser.parse("Làm dự án 1 tiếng rưỡi tối nay", baseDate)
        assertEquals(ActivityCategory.WORK, r1.category)
        assertEquals(90, r1.durationMinutes)
        assertEquals(TimeOfDay.EVENING, r1.timeOfDay)

        val r2 = parser.parse("Thiền nửa tiếng buổi sáng", baseDate)
        assertEquals(ActivityCategory.PERSONAL, r2.category)
        assertEquals(30, r2.durationMinutes)
        assertEquals(TimeOfDay.MORNING, r2.timeOfDay)

        val r3 = parser.parse("Ôn thi 1 giờ 15 phút", baseDate)
        assertEquals(ActivityCategory.STUDY, r3.category)
        assertEquals(75, r3.durationMinutes)
    }

    @Test
    fun parsesMixedVietnameseEnglishAndYesterdayDate() {
        val mixed = parser.parse("Code Kotlin 2 tiếng tối nay", baseDate)
        assertEquals(ActivityCategory.STUDY, mixed.category)
        assertEquals(120, mixed.durationMinutes)
        assertEquals(TimeOfDay.EVENING, mixed.timeOfDay)
        assertEquals("Code Kotlin", mixed.detectedAction)

        val yesterday = parser.parse("Hôm qua đọc sách 40 phút", baseDate)
        assertEquals(ActivityCategory.STUDY, yesterday.category)
        assertEquals(40, yesterday.durationMinutes)
        assertEquals(baseDate.minusDays(1), yesterday.activityDate)
        assertEquals("Đọc sách", yesterday.detectedAction)
    }

    @Test
    fun parsesUnaccentedVietnameseKeywordsAccurately() {
        val gym = parser.parse("tap gym 1h30p chieu nay", baseDate)
        assertEquals(ActivityCategory.FITNESS, gym.category)
        assertEquals(90, gym.durationMinutes)
        assertEquals(TimeOfDay.AFTERNOON, gym.timeOfDay)

        val work = parser.parse("hop bao cao 25 phut sang nay", baseDate)
        assertEquals(ActivityCategory.WORK, work.category)
        assertEquals(25, work.durationMinutes)
        assertEquals(TimeOfDay.MORNING, work.timeOfDay)
    }
}
