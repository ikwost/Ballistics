package com.eli.ballisticspec.core.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShotTimerModelsTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun drillPresetSteelChallengeHasNoShotCapAnd30sTimeLimit() {
        val steel = DrillPreset.STEEL_CHALLENGE
        assertNull(steel.targetShots)
        assertEquals(3500L, steel.defaultParMs)
        assertEquals(30_000L, steel.defaultStageTimeLimitMs)

        DrillPreset.entries
            .filter { it != DrillPreset.STEEL_CHALLENGE }
            .forEach { preset ->
                assertNull("Expected null defaultStageTimeLimitMs for $preset", preset.defaultStageTimeLimitMs)
            }
        assertEquals(6, DrillPreset.BILL_DRILL.targetShots)
        assertEquals(3000L, DrillPreset.BILL_DRILL.defaultParMs)
        assertEquals(12, DrillPreset.EL_PRESIDENTE.targetShots)
        assertEquals(10_000L, DrillPreset.EL_PRESIDENTE.defaultParMs)
        assertEquals(3, DrillPreset.MOZAMBIQUE.targetShots)
        assertEquals(2500L, DrillPreset.MOZAMBIQUE.defaultParMs)
        assertEquals(6, DrillPreset.FAST_DRILL.targetShots)
        assertEquals(5000L, DrillPreset.FAST_DRILL.defaultParMs)
        assertEquals(1, DrillPreset.DRAW_FIRST_SHOT.targetShots)
        assertEquals(1500L, DrillPreset.DRAW_FIRST_SHOT.defaultParMs)
        assertNull(DrillPreset.FREE_PRACTICE.targetShots)
        assertNull(DrillPreset.FREE_PRACTICE.defaultParMs)
        assertNull(DrillPreset.CUSTOM.targetShots)
        assertNull(DrillPreset.CUSTOM.defaultParMs)
    }

    @Test
    fun stoppedStateSnapshotDefaultsAndJsonRoundTrip() {
        val shot = ShotRecord(
            id = "shot-1",
            sessionId = "sess-1",
            shotNumber = 1,
            splitTimeMillis = 1250L,
            absoluteTimeMillis = 1250L,
            peakRms = 0.85f
        )
        val stopped = TimerState.Stopped(
            totalTimeMillis = 1250L,
            shotCount = 1,
            splits = listOf(shot)
        )
        assertFalse(stopped.isParExceeded)
        assertNull(stopped.parTimeMillis)
        assertNull(stopped.stageTimeLimitMillis)
        assertEquals(DrillPreset.CUSTOM, stopped.drillPreset)
        assertEquals(TimerOperatingMode.LIVE_FIRE, stopped.operatingMode)
        assertEquals(RangeEnvironment.OUTDOOR_FAST, stopped.rangeEnvironment)
        assertEquals(0.80f, stopped.sensitivityThreshold, 1e-6f)
        assertEquals(100, stopped.echoLockoutMs)

        val customStopped = TimerState.Stopped(
            totalTimeMillis = 2500L,
            shotCount = 1,
            splits = listOf(shot),
            isParExceeded = true,
            parTimeMillis = 2000L,
            stageTimeLimitMillis = 30_000L,
            drillPreset = DrillPreset.STEEL_CHALLENGE,
            operatingMode = TimerOperatingMode.DRY_FIRE,
            rangeEnvironment = RangeEnvironment.INDOOR_REVERB,
            sensitivityThreshold = 0.55f,
            echoLockoutMs = 150
        )
        val encoded = json.encodeToString<TimerState>(customStopped)
        val decoded = json.decodeFromString<TimerState>(encoded)
        assertEquals(customStopped, decoded)
    }

    @Test
    fun stoppedStateDeserializesLegacyJsonMissingNewSnapshotFields() {
        val legacyJson = """
            {
              "type": "com.eli.ballisticspec.core.model.TimerState.Stopped",
              "totalTimeMillis": 2100,
              "shotCount": 1,
              "splits": [],
              "isParExceeded": true
            }
        """.trimIndent()
        val decoded = json.decodeFromString<TimerState>(legacyJson) as TimerState.Stopped
        assertEquals(2100L, decoded.totalTimeMillis)
        assertEquals(1, decoded.shotCount)
        assertTrue(decoded.isParExceeded)
        assertNull(decoded.parTimeMillis)
        assertNull(decoded.stageTimeLimitMillis)
        assertEquals(DrillPreset.CUSTOM, decoded.drillPreset)
        assertEquals(TimerOperatingMode.LIVE_FIRE, decoded.operatingMode)
        assertEquals(RangeEnvironment.OUTDOOR_FAST, decoded.rangeEnvironment)
        assertEquals(0.80f, decoded.sensitivityThreshold, 1e-6f)
        assertEquals(100, decoded.echoLockoutMs)
    }

    @Test
    fun shotTimerSessionStageTimeLimitMillisDefaultAndRetention() {
        val defaultSession = ShotTimerSession(
            id = "s-default",
            title = "Default",
            timestampEpochMillis = 1000L,
            totalTimeMillis = 1000L,
            shotCount = 1,
            firstShotMillis = 1000L,
            averageSplitMillis = 0L,
            bestSplitMillis = 0L,
            worstSplitMillis = 0L
        )
        assertNull(defaultSession.stageTimeLimitMillis)

        val cappedSession = defaultSession.copy(
            drillPreset = DrillPreset.STEEL_CHALLENGE,
            stageTimeLimitMillis = 30_000L
        )
        assertEquals(30_000L, cappedSession.stageTimeLimitMillis)
        val decoded = json.decodeFromString<ShotTimerSession>(json.encodeToString(cappedSession))
        assertEquals(30_000L, decoded.stageTimeLimitMillis)
    }

    @Test
    fun shotRecordGraceWindowAndOvertimePenaltyBoundaries() {
        val onTime = ShotRecord(
            sessionId = "s", shotNumber = 1, splitTimeMillis = 1000L, absoluteTimeMillis = 1000L,
            isLate = false, deltaToParMillis = -500L
        )
        assertFalse(onTime.isWithinGraceWindow)
        assertFalse(onTime.isOvertimePenalty)

        val lateNullDelta = ShotRecord(
            sessionId = "s", shotNumber = 2, splitTimeMillis = 100L, absoluteTimeMillis = 1100L,
            isLate = true, deltaToParMillis = null
        )
        assertFalse(lateNullDelta.isWithinGraceWindow)
        assertFalse(lateNullDelta.isOvertimePenalty)

        val exactGraceBoundary = ShotRecord(
            sessionId = "s", shotNumber = 3, splitTimeMillis = 300L, absoluteTimeMillis = 2300L,
            isLate = true, deltaToParMillis = 300L
        )
        assertTrue(exactGraceBoundary.isWithinGraceWindow)
        assertFalse(exactGraceBoundary.isOvertimePenalty)

        val exactOvertimeBoundary = ShotRecord(
            sessionId = "s", shotNumber = 4, splitTimeMillis = 301L, absoluteTimeMillis = 2301L,
            isLate = true, deltaToParMillis = 301L
        )
        assertFalse(exactOvertimeBoundary.isWithinGraceWindow)
        assertTrue(exactOvertimeBoundary.isOvertimePenalty)
    }
}
