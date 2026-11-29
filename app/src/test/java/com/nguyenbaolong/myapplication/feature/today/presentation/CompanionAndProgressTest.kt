package com.nguyenbaolong.myapplication.feature.today.presentation

import com.nguyenbaolong.myapplication.core.ui.HabitatTheme
import com.nguyenbaolong.myapplication.core.ui.SkyTimeOfDay
import com.nguyenbaolong.myapplication.core.ui.resolveSkyTimeOfDay
import com.nguyenbaolong.myapplication.ui.theme.ProgressHigh
import com.nguyenbaolong.myapplication.ui.theme.ProgressLow
import com.nguyenbaolong.myapplication.ui.theme.ProgressMid
import com.nguyenbaolong.myapplication.ui.theme.progressColorFor
import org.junit.Assert.assertEquals
import org.junit.Test

class CompanionAndProgressTest {

    @Test
    fun companionStageMapsXpBoundariesAccurately() {
        // Stage 1: 0..59 XP (Seedling)
        assertEquals(1, getCompanionStage(0).stageNumber)
        assertEquals("Effort Sprout", getCompanionStage(0).name)
        assertEquals(1, getCompanionStage(59).stageNumber)

        // Stage 2: 60..159 XP (Sapling)
        assertEquals(2, getCompanionStage(60).stageNumber)
        assertEquals("Growing Sapling", getCompanionStage(60).name)
        assertEquals(2, getCompanionStage(159).stageNumber)

        // Stage 3: 160..319 XP (Blooming)
        assertEquals(3, getCompanionStage(160).stageNumber)
        assertEquals("Blooming Tree", getCompanionStage(160).name)
        assertEquals(3, getCompanionStage(319).stageNumber)

        // Stage 4: 320+ XP (Cosmic Guardian)
        assertEquals(4, getCompanionStage(320).stageNumber)
        assertEquals("Cosmic Guardian", getCompanionStage(320).name)
        assertEquals(4, getCompanionStage(999).stageNumber)
    }

    @Test
    fun progressColorFollowsStrictSemanticThresholds() {
        // < 50% -> Crimson Red (ProgressLow)
        assertEquals(ProgressLow, progressColorFor(0))
        assertEquals(ProgressLow, progressColorFor(25))
        assertEquals(ProgressLow, progressColorFor(49))

        // 50% to < 70% -> Amber Yellow (ProgressMid)
        assertEquals(ProgressMid, progressColorFor(50))
        assertEquals(ProgressMid, progressColorFor(60))
        assertEquals(ProgressMid, progressColorFor(69))

        // >= 70% -> Emerald Green (ProgressHigh)
        assertEquals(ProgressHigh, progressColorFor(70))
        assertEquals(ProgressHigh, progressColorFor(85))
        assertEquals(ProgressHigh, progressColorFor(100))
    }

    @Test
    fun rescueModeActivatesOnlyAfter19HoursAndUnder30Percent() {
        assertEquals(false, shouldShowRescueMode(hourOfDay = 18, completionPercentage = 0))
        assertEquals(false, shouldShowRescueMode(hourOfDay = 19, completionPercentage = 30))
        assertEquals(false, shouldShowRescueMode(hourOfDay = 21, completionPercentage = 50))
        assertEquals(true, shouldShowRescueMode(hourOfDay = 19, completionPercentage = 29))
        assertEquals(true, shouldShowRescueMode(hourOfDay = 22, completionPercentage = 0))
    }

    @Test
    fun habitatThemeResolvesAndFallsBackCleanly() {
        assertEquals(6, HabitatTheme.entries.size)
        assertEquals(HabitatTheme.AUTUMN_RIVERSIDE, HabitatTheme.fromId("autumn_riverside"))
        assertEquals(HabitatTheme.HANOI_LANTERN_NIGHT, HabitatTheme.fromId("hanoi_lantern_night"))
        assertEquals(HabitatTheme.SUNNY_MEADOW, HabitatTheme.fromId("unknown_id"))
        assertEquals(HabitatTheme.SUNNY_MEADOW, HabitatTheme.fromId(null))
    }

    @Test
    fun resolveSkyTimeOfDayMapsAll24Hours() {
        assertEquals(SkyTimeOfDay.MORNING, resolveSkyTimeOfDay(6))
        assertEquals(SkyTimeOfDay.MORNING, resolveSkyTimeOfDay(10))
        assertEquals(SkyTimeOfDay.AFTERNOON, resolveSkyTimeOfDay(11))
        assertEquals(SkyTimeOfDay.AFTERNOON, resolveSkyTimeOfDay(16))
        assertEquals(SkyTimeOfDay.SUNSET, resolveSkyTimeOfDay(17))
        assertEquals(SkyTimeOfDay.SUNSET, resolveSkyTimeOfDay(19))
        assertEquals(SkyTimeOfDay.NIGHT, resolveSkyTimeOfDay(20))
        assertEquals(SkyTimeOfDay.NIGHT, resolveSkyTimeOfDay(3))
    }
}
