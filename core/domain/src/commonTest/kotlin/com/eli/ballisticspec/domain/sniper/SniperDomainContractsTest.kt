package com.eli.ballisticspec.domain.sniper

import com.eli.ballisticspec.domain.util.DensityAltitudeRejection
import com.eli.ballisticspec.domain.util.DensityAltitudeResolver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SniperDomainContractsTest {

    @Test
    fun densityAltitudeResolutionMatchesMoistAirCornersAndRejections() {
        val seaLevel = DensityAltitudeResolution.resolve(0f, 30f, 50f)
        assertTrue(seaLevel is DensityAltitudeResolution.Success)
        assertEquals(1074.0332f, seaLevel.atmosphere.stationPressureHpa, 0.002f)
        assertEquals(50f, seaLevel.atmosphere.relativeHumidityPercent, 0f)

        for (t in listOf(-50f, 60f)) {
            for (rh in listOf(0f, 100f)) {
                for (p in listOf(300f, 1200f)) {
                    val da = DensityAltitudeResolver.computeMoistAtmosphereValues(p, t, rh)
                        .densityAltitudeMeters
                    val resolved = resolveDensityAltitude(da, t, rh)
                    assertTrue(resolved is DensityAltitudeResolution.Success)
                    assertEquals(p, resolved.atmosphere.stationPressureHpa, 0.001f)
                }
            }
        }

        val badTemp = DensityAltitudeResolution.resolve(0f, 60.001f, 50f)
        assertEquals(
            DensityAltitudeResolution.Rejected(DensityAltitudeRejection.InvalidInput),
            badTemp
        )
        val badHumidity = DensityAltitudeResolution.resolve(0f, 20f, 100.001f)
        assertEquals(
            DensityAltitudeResolution.Rejected(DensityAltitudeRejection.InvalidHumidity),
            badHumidity
        )
        val unsupported = DensityAltitudeResolution.resolve(-10_000f, 50f, 0f)
        assertEquals(
            DensityAltitudeResolution.Rejected(DensityAltitudeRejection.UnsupportedCombination),
            unsupported
        )
    }

    @Test
    fun stageCountdownPreservesFractionalPauseAndTicksToZero() {
        var timer = StageCountdownState()
        assertEquals(90_000L, timer.remainingMillis)
        assertEquals(90, timer.displaySeconds)
        assertFalse(timer.isRunning)
        assertNull(timer.nextTickDelayMillis())

        // Start at 1_000 ms virtual clock; advance 1_750 ms -> 88_250 ms left (89 ceiling seconds).
        timer = timer.toggle(nowMillis = 1_000L)
        assertTrue(timer.isRunning)
        assertEquals(90, timer.displaySeconds)
        assertEquals(1_000L, timer.nextTickDelayMillis())

        timer = timer.toggle(nowMillis = 2_750L)
        assertFalse(timer.isRunning)
        assertEquals(88_250L, timer.remainingMillis)
        assertEquals(89, timer.displaySeconds)
        assertNull(timer.nextTickDelayMillis())

        // Resume after 30s idle; next second change occurs cleanly in 250 ms.
        timer = timer.toggle(nowMillis = 32_750L)
        assertTrue(timer.isRunning)
        assertEquals(250L, timer.nextTickDelayMillis())

        timer = timer.tick(nowMillis = 33_000L)
        assertTrue(timer.isRunning)
        assertEquals(88_000L, timer.remainingMillis)
        assertEquals(88, timer.displaySeconds)
        assertEquals(1_000L, timer.nextTickDelayMillis())

        // Simulate delayed wake 5_100 ms later -> jumps to 83s with 900 ms to next second boundary.
        timer = timer.tick(nowMillis = 38_100L)
        assertTrue(timer.isRunning)
        assertEquals(82_900L, timer.remainingMillis)
        assertEquals(83, timer.displaySeconds)
        assertEquals(900L, timer.nextTickDelayMillis())

        // Expire past deadline -> stops cleanly at 0 and stays at 0 on toggle until reset.
        timer = timer.tick(nowMillis = 200_000L)
        assertFalse(timer.isRunning)
        assertEquals(0L, timer.remainingMillis)
        assertEquals(0, timer.displaySeconds)
        assertNull(timer.nextTickDelayMillis())

        val toggledAtZero = timer.toggle(nowMillis = 205_000L)
        assertFalse(toggledAtZero.isRunning)
        assertEquals(0, toggledAtZero.displaySeconds)

        val reset = toggledAtZero.reset()
        assertEquals(StageCountdownState(), reset)
    }
}
