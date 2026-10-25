package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

/** Full production-path fixture coverage; no terminal-state or apex accuracy claim. */
class BallisticTrajectoryTableHorizonBoundaryTest {
    private fun requireHorizonGuard(velocity: Float, zeroMeters: Float) {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = velocity,
            ballisticCoefficientG1 = .01f,
            sightHeightInches = .1f,
            riserHeightInches = 0f,
            zeroDistance = zeroMeters,
            unitSystem = MeasurementUnitSystem.METRIC,
            customDistances = emptyList()
        )
        try {
            BallisticTrajectoryMath.calculateTrajectory(params)
            fail("Expected the full-table 12-second reachability guard")
        } catch (exception: IllegalStateException) {
            assertEquals(IllegalStateException::class.java, exception.javaClass)
            assertEquals(
                "Trajectory did not reach every requested distance within 12 seconds",
                exception.message
            )
            println("HORIZON_GUARD velocity=$velocity zeroMeters=$zeroMeters ${exception.javaClass.name}: ${exception.message}")
        }
    }

    @Test fun fastLowBcDefaultTableIsUnavailableWithinTwelveSeconds() {
        requireHorizonGuard(2000f, 45.5f)
    }

    @Test fun slowLowBcDefaultTableIsUnavailableWithinTwelveSeconds() {
        requireHorizonGuard(50f, 1.2f)
    }
}
