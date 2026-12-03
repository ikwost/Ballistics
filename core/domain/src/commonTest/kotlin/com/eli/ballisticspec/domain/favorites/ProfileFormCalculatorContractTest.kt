package com.eli.ballisticspec.domain.favorites

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MvTempNode
import com.eli.ballisticspec.core.model.StabilityClassification
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProfileFormCalculatorContractTest {

    @Test
    fun calculateStabilityComputesImperialMetricFallbackAndMissingFields() {
        val missing = ProfileFormCalculator.calculateStability(
            bulletGrain = "",
            caliberPreset = CaliberPreset.CAL_223_REM,
            bulletLengthInches = "0.85",
            barrelTwistInches = "8.0",
            velocityValue = "2800",
            isVelocityMps = false
        )
        assertNull(missing.factor)
        assertNull(missing.classification)

        val imperial = ProfileFormCalculator.calculateStability(
            bulletGrain = "77",
            caliberPreset = CaliberPreset.CAL_223_REM,
            bulletLengthInches = "1.0",
            barrelTwistInches = "8.0",
            velocityValue = "2750",
            isVelocityMps = false
        )
        assertNotNull(imperial.factor)
        assertEquals(StabilityClassification.OPTIMAL, imperial.classification)

        val metric = ProfileFormCalculator.calculateStability(
            bulletGrain = "77",
            caliberPreset = CaliberPreset.CAL_223_REM,
            bulletLengthInches = "1.0",
            barrelTwistInches = "8.0",
            velocityValue = "838.2",
            isVelocityMps = true
        )
        assertNotNull(metric.factor)
        assertEquals(imperial.factor!!, metric.factor!!, 0.01f)

        val fallbackVelocity = ProfileFormCalculator.calculateStability(
            bulletGrain = "77",
            caliberPreset = CaliberPreset.CAL_223_REM,
            bulletLengthInches = "1.0",
            barrelTwistInches = "8.0",
            velocityValue = "invalid",
            isVelocityMps = true
        )
        val explicit2800 = ProfileFormCalculator.calculateStability(
            bulletGrain = "77",
            caliberPreset = CaliberPreset.CAL_223_REM,
            bulletLengthInches = "1.0",
            barrelTwistInches = "8.0",
            velocityValue = "2800",
            isVelocityMps = false
        )
        assertEquals(explicit2800.factor!!, fallbackVelocity.factor!!, 1e-5f)
    }

    @Test
    fun defaultMvTemperatureNodeConvertsMetricAndStepsTenDegrees() {
        val first = ProfileFormCalculator.defaultMvTemperatureNode(
            rawVelocity = "850",
            isMps = true,
            nodes = emptyList()
        )
        assertEquals(15f, first.temperatureCelsius)
        assertTrue(first.velocityFps > 2700f)

        val second = ProfileFormCalculator.defaultMvTemperatureNode(
            rawVelocity = "invalid",
            isMps = false,
            nodes = listOf(MvTempNode(25f, 2780f))
        )
        assertEquals(35f, second.temperatureCelsius)
        assertEquals(2800f, second.velocityFps)
    }

    @Test
    fun convertVelocityUnitHandlesSameUnitValidSwitchAndU04Overflow() {
        val same = ProfileFormCalculator.convertVelocityUnit("2800", currentIsMps = false, targetIsMps = false)
        assertFalse(same.conversionFailed)
        assertFalse(same.isVelocityMps)
        assertEquals("2800", same.velocityValue)

        val toMps = ProfileFormCalculator.convertVelocityUnit("2800", currentIsMps = false, targetIsMps = true)
        assertFalse(toMps.conversionFailed)
        assertTrue(toMps.isVelocityMps)
        assertEquals("853", toMps.velocityValue)

        val overflow = ProfileFormCalculator.convertVelocityUnit("1e39", currentIsMps = false, targetIsMps = true)
        assertTrue(overflow.conversionFailed)
        assertFalse(overflow.isVelocityMps)
        assertEquals("1e39", overflow.velocityValue)
    }

    @Test
    fun normalizeDefaultHundredAndPresetDefaultsMatchExpectedValues() {
        assertEquals("100", ProfileFormCalculator.normalizeDefaultHundredDistanceText("100.0"))
        assertEquals("100", ProfileFormCalculator.normalizeDefaultHundredDistanceText("91.44"))
        assertEquals("100", ProfileFormCalculator.normalizeDefaultHundredDistanceText("109.36"))
        assertEquals("250", ProfileFormCalculator.normalizeDefaultHundredDistanceText("250"))
        assertEquals("abc", ProfileFormCalculator.normalizeDefaultHundredDistanceText("abc"))

        val gunDefaults = ProfileFormCalculator.defaultsForGunType(
            preset = GunTypePreset.AR15,
            isVelocityMps = false,
            currentVelocity = "",
            currentBc = "",
            currentGrain = ""
        )
        assertEquals(CaliberPreset.CAL_223_REM, gunDefaults.selectedCaliber)
        assertEquals(GunTypePreset.AR15.defaultTurret, gunDefaults.selectedTurret)
        assertNotNull(gunDefaults.selectedAmmoPreset)
        assertNotNull(gunDefaults.stability.factor)

        val ammoMetricDefaults = ProfileFormCalculator.defaultsForAmmoPreset(
            preset = AmmoTrajectoryPreset.CREEDMOOR_65,
            isVelocityMps = true
        )
        assertEquals(CaliberPreset.CAL_65_CREEDMOOR, ammoMetricDefaults.selectedCaliber)
        assertNull(ammoMetricDefaults.selectedTurret)
        assertEquals(AmmoTrajectoryPreset.CREEDMOOR_65, ammoMetricDefaults.selectedAmmoPreset)
        assertEquals("140", ammoMetricDefaults.bulletGrain)
        assertNotNull(ammoMetricDefaults.stability.factor)
    }
}
