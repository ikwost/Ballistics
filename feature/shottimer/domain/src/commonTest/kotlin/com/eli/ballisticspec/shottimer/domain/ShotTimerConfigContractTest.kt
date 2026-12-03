package com.eli.ballisticspec.shottimer.domain

import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShotTimerConfigContractTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun defaultConfigMatchesShippedDefaults() {
        val config = ShotTimerConfig()
        assertEquals(StartDelayMode.RANDOM_1_3S, config.delayMode)
        assertEquals(0.80f, config.sensitivityThreshold, 0f)
        assertEquals(100, config.echoLockoutMs)
        assertNull(config.parTimeMillis)
        assertNull(config.stageTimeLimitMillis)
        assertEquals(DrillTimingMode.PRESET_DEFAULT, config.timingMode)
        assertEquals(RangeEnvironment.OUTDOOR_FAST, config.rangeEnvironment)
        assertEquals(TimerOperatingMode.LIVE_FIRE, config.operatingMode)
        assertEquals(DrillPreset.FREE_PRACTICE, config.drillPreset)
        assertNull(config.customRifleName)
        assertNull(config.customCaliberName)
        assertFalse(config.hasTimingConflict)
    }

    @Test
    fun normalizedReplacesInvalidRestoredFieldsAndPreservesValidOnes() {
        val valid = ShotTimerConfig(sensitivityThreshold = 0.65f, echoLockoutMs = 150, parTimeMillis = 2_500L)
        assertTrue(valid.normalized() === valid)

        for (nonFinite in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            val restored = ShotTimerConfig(
                sensitivityThreshold = nonFinite,
                echoLockoutMs = -1,
                parTimeMillis = 0L,
                stageTimeLimitMillis = -5L
            ).normalized()
            assertEquals(ShotTimerConfig.DEFAULT_SENSITIVITY_THRESHOLD, restored.sensitivityThreshold, 0f)
            assertEquals(ShotTimerConfig.DEFAULT_ECHO_LOCKOUT_MS, restored.echoLockoutMs)
            assertNull(restored.parTimeMillis)
            assertNull(restored.stageTimeLimitMillis)
        }
    }

    @Test
    fun invalidSetterInputsReturnSameInstanceWithoutMutation() {
        val baseline = ShotTimerConfig(
            sensitivityThreshold = 0.65f,
            echoLockoutMs = 150,
            parTimeMillis = 2_500L,
            stageTimeLimitMillis = 5_000L,
            timingMode = DrillTimingMode.CUSTOM
        )

        for (invalid in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertTrue(baseline.withSensitivity(invalid) === baseline)
        }
        assertTrue(baseline.withLockout(-1) === baseline)
        assertTrue(baseline.withParTime(-1L) === baseline)
        assertTrue(baseline.withStageTimeLimit(-1L) === baseline)
        assertTrue(
            baseline.withDrillTiming(
                mode = DrillTimingMode.CUSTOM,
                parTimeMs = -10L,
                stageTimeLimitMs = 6_000L
            ) === baseline
        )
        assertTrue(
            baseline.withDrillTiming(
                mode = DrillTimingMode.CUSTOM,
                parTimeMs = 1_500L,
                stageTimeLimitMs = -10L
            ) === baseline
        )
    }

    @Test
    fun zeroParAndZeroLimitNormalizeToNullAndSelectCustomMode() {
        val cleared = ShotTimerConfig()
            .withParTime(0L)
            .withStageTimeLimit(0L)

        assertNull(cleared.parTimeMillis)
        assertNull(cleared.stageTimeLimitMillis)
        assertEquals(DrillTimingMode.CUSTOM, cleared.timingMode)
    }

    @Test
    fun drillPresetsAndTimingModeTransitionsBehavePredictably() {
        val bill = ShotTimerConfig().withDrillPreset(DrillPreset.BILL_DRILL)
        assertEquals(DrillPreset.BILL_DRILL, bill.drillPreset)
        assertEquals(3_000L, bill.parTimeMillis)
        assertEquals(DrillTimingMode.PRESET_DEFAULT, bill.timingMode)

        val steel = bill.withDrillPreset(DrillPreset.STEEL_CHALLENGE)
        assertEquals(3_500L, steel.parTimeMillis)
        assertEquals(30_000L, steel.stageTimeLimitMillis)
        assertEquals(DrillTimingMode.PRESET_DEFAULT, steel.timingMode)

        val customOverride = steel.withDrillTiming(
            mode = DrillTimingMode.CUSTOM,
            parTimeMs = 1_500L,
            stageTimeLimitMs = 12_000L
        )
        assertEquals(DrillTimingMode.CUSTOM, customOverride.timingMode)
        assertEquals(1_500L, customOverride.parTimeMillis)
        assertEquals(12_000L, customOverride.stageTimeLimitMillis)

        val restoredPresetDefault = customOverride.withPresetDefaultDrillTiming()
        assertEquals(DrillTimingMode.PRESET_DEFAULT, restoredPresetDefault.timingMode)
        assertEquals(3_500L, restoredPresetDefault.parTimeMillis)
        assertEquals(30_000L, restoredPresetDefault.stageTimeLimitMillis)

        val customPresetPreservesTimes = customOverride.withDrillPreset(DrillPreset.CUSTOM)
        assertEquals(DrillPreset.CUSTOM, customPresetPreservesTimes.drillPreset)
        assertEquals(DrillTimingMode.CUSTOM, customPresetPreservesTimes.timingMode)
        assertEquals(1_500L, customPresetPreservesTimes.parTimeMillis)
        assertEquals(12_000L, customPresetPreservesTimes.stageTimeLimitMillis)

        val free = customOverride.withDrillPreset(DrillPreset.FREE_PRACTICE)
        assertEquals(DrillPreset.FREE_PRACTICE, free.drillPreset)
        assertNull(free.parTimeMillis)
        assertNull(free.stageTimeLimitMillis)
        assertEquals(DrillTimingMode.PRESET_DEFAULT, free.timingMode)
    }

    @Test
    fun gunTypePresetsCustomRifleAndClearSelectionMapCorrectly() {
        for (preset in GunTypePreset.entries) {
            val updated = ShotTimerConfig().withGunTypePreset(preset)
            assertEquals(ShotTimerConfig.gunTypePresetName(preset), updated.customRifleName)
            assertEquals(preset.defaultCaliber.canonicalDisplayName, updated.customCaliberName)
        }

        val ar15 = ShotTimerConfig().withGunTypePreset(GunTypePreset.AR15)
        assertEquals("AR-15 / M4", ar15.customRifleName)
        assertEquals(".223 Rem / 5.56mm", ar15.customCaliberName)

        val blankCustom = ar15.withCustomRifle("   ", "  ")
        assertEquals(ShotTimerConfig.DEFAULT_CUSTOM_RIFLE_NAME, blankCustom.customRifleName)
        assertNull(blankCustom.customCaliberName)

        val trimmedCustom = ar15.withCustomRifle("  Match Rifle  ", " 6mm Dasher ")
        assertEquals("Match Rifle", trimmedCustom.customRifleName)
        assertEquals("6mm Dasher", trimmedCustom.customCaliberName)

        val cleared = trimmedCustom.withClearedRifleSelection()
        assertNull(cleared.customRifleName)
        assertNull(cleared.customCaliberName)
    }

    @Test
    fun timingConflictAndSuggestedLimitRespectGracePeriodAndLongMax() {
        assertFalse(ShotTimerConfig.hasDrillTimingConflict(null, 5_000L))
        assertFalse(ShotTimerConfig.hasDrillTimingConflict(2_000L, null))
        assertTrue(ShotTimerConfig.hasDrillTimingConflict(2_000L, 2_000L))
        assertTrue(ShotTimerConfig.hasDrillTimingConflict(2_000L, 2_300L))
        assertFalse(ShotTimerConfig.hasDrillTimingConflict(2_000L, 2_301L))

        val conflictingCustom = ShotTimerConfig(
            parTimeMillis = 2_000L,
            stageTimeLimitMillis = 2_300L,
            timingMode = DrillTimingMode.CUSTOM
        )
        assertTrue(conflictingCustom.hasTimingConflict)
        assertFalse(conflictingCustom.copy(timingMode = DrillTimingMode.PRESET_DEFAULT).hasTimingConflict)

        assertEquals(3_000L, ShotTimerConfig.suggestedStageTimeLimitMillis(2_000L))
        assertEquals(Long.MAX_VALUE, ShotTimerConfig.suggestedStageTimeLimitMillis(Long.MAX_VALUE - 500L))
    }

    @Test
    fun serializationWireFormatMatchesPartialRestoredJsonAndRoundTrips() {
        val partialRaw = """{"sensitivityThreshold":0.65,"echoLockoutMs":-1,"parTimeMillis":-1}"""
        val restored = json.decodeFromString<ShotTimerConfig>(partialRaw).normalized()
        assertEquals(0.65f, restored.sensitivityThreshold, 0f)
        assertEquals(100, restored.echoLockoutMs)
        assertNull(restored.parTimeMillis)

        val configured = ShotTimerConfig(
            delayMode = StartDelayMode.FIXED_3S,
            sensitivityThreshold = 0.65f,
            echoLockoutMs = 150,
            parTimeMillis = 2_500L,
            stageTimeLimitMillis = 6_000L,
            timingMode = DrillTimingMode.CUSTOM,
            rangeEnvironment = RangeEnvironment.INDOOR_REVERB,
            operatingMode = TimerOperatingMode.DRY_FIRE,
            drillPreset = DrillPreset.BILL_DRILL,
            customRifleName = "AR-15 / M4",
            customCaliberName = ".223 Rem / 5.56mm"
        )
        val encoded = json.encodeToString(configured)
        val decoded = json.decodeFromString<ShotTimerConfig>(encoded)
        assertEquals(configured, decoded)
    }
}
