package com.eli.ballisticspec.shottimer.ui.state

import androidx.lifecycle.SavedStateHandle
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ShotTimerConfigManagerTest {

    @Test
    fun testDefaultValues() {
        val handle = SavedStateHandle()
        val manager = ShotTimerConfigManager(handle)

        assertEquals(StartDelayMode.RANDOM_1_3S, manager.config.delayMode)
        assertEquals(0.80f, manager.config.sensitivityThreshold, 0.001f)
        assertEquals(100, manager.config.echoLockoutMs)
        assertNull(manager.config.parTimeMillis)
        assertEquals(RangeEnvironment.OUTDOOR_FAST, manager.config.rangeEnvironment)
        assertEquals(TimerOperatingMode.LIVE_FIRE, manager.config.operatingMode)
        assertEquals(DrillPreset.FREE_PRACTICE, manager.config.drillPreset)
        assertNull(manager.config.customRifleName)
        assertNull(manager.config.customCaliberName)
    }

    @Test
    fun testUpdatingConfigUpdatesSavedStateHandleAndFlow() {
        val handle = SavedStateHandle()
        val manager = ShotTimerConfigManager(handle)

        manager.setDelayMode(StartDelayMode.FIXED_3S)
        manager.setSensitivity(0.65f)
        manager.setLockout(150)
        manager.setParTime(3500L)
        manager.setRangeEnvironment(RangeEnvironment.INDOOR_REVERB)
        manager.setOperatingMode(TimerOperatingMode.DRY_FIRE)
        manager.setDrillPreset(DrillPreset.BILL_DRILL)

        assertEquals(StartDelayMode.FIXED_3S, manager.config.delayMode)
        assertEquals(0.65f, manager.config.sensitivityThreshold, 0.001f)
        assertEquals(150, manager.config.echoLockoutMs)
        assertEquals(3000L, manager.config.parTimeMillis) // Preset defaultParMs applied
        assertEquals(RangeEnvironment.INDOOR_REVERB, manager.config.rangeEnvironment)
        assertEquals(TimerOperatingMode.DRY_FIRE, manager.config.operatingMode)
        assertEquals(DrillPreset.BILL_DRILL, manager.config.drillPreset)

        // Verify Flow emits latest value
        assertEquals(manager.config, manager.configFlow.value)

        // Verify SavedStateHandle received serialized json
        val serializedJson = handle.get<String>("shot_timer_config")
        assertNotNull(serializedJson)

        // Restore from SavedStateHandle
        val restoredManager = ShotTimerConfigManager(handle)
        assertEquals(StartDelayMode.FIXED_3S, restoredManager.config.delayMode)
        assertEquals(0.65f, restoredManager.config.sensitivityThreshold, 0.001f)
        assertEquals(150, restoredManager.config.echoLockoutMs)
        assertEquals(3000L, restoredManager.config.parTimeMillis)
        assertEquals(RangeEnvironment.INDOOR_REVERB, restoredManager.config.rangeEnvironment)
        assertEquals(TimerOperatingMode.DRY_FIRE, restoredManager.config.operatingMode)
        assertEquals(DrillPreset.BILL_DRILL, restoredManager.config.drillPreset)
    }

    @Test
    fun testGunTypePresetSelection() {
        val handle = SavedStateHandle()
        val manager = ShotTimerConfigManager(handle)

        manager.setGunTypePreset(GunTypePreset.AR15)
        assertEquals("AR-15 / M4", manager.config.customRifleName)
        assertEquals(".223 Rem / 5.56mm", manager.config.customCaliberName)

        manager.clearRifleSelection()
        assertNull(manager.config.customRifleName)
        assertNull(manager.config.customCaliberName)
    }

    @Test
    fun testSwitchingFromPresetToFreePracticeClearsParTime() {
        val handle = SavedStateHandle()
        val manager = ShotTimerConfigManager(handle)

        // Select Bill Drill (par = 3000L)
        manager.setDrillPreset(DrillPreset.BILL_DRILL)
        assertEquals(3000L, manager.config.parTimeMillis)

        // Switch to Free Practice (par should become null)
        manager.setDrillPreset(DrillPreset.FREE_PRACTICE)
        assertEquals(DrillPreset.FREE_PRACTICE, manager.config.drillPreset)
        assertNull(manager.config.parTimeMillis)
    }

    @Test
    fun testCustomDrillPreservesCustomParTime() {
        val handle = SavedStateHandle()
        val manager = ShotTimerConfigManager(handle)

        // Set custom par time of 4.5s
        manager.setParTime(4500L)
        assertEquals(4500L, manager.config.parTimeMillis)

        // Set drill preset to CUSTOM
        manager.setDrillPreset(DrillPreset.CUSTOM)
        assertEquals(DrillPreset.CUSTOM, manager.config.drillPreset)
        assertEquals(4500L, manager.config.parTimeMillis)
    }
}
