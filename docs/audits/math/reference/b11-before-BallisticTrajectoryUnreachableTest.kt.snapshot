package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import org.junit.Test

class BallisticTrajectoryUnreachableTest {
    @Test(expected = IllegalStateException::class, timeout = 10000)
    fun tableDoesNotLabelTerminalStateAsUnreachedRange() {
        BallisticTrajectoryMath.calculateTrajectory(
            BallisticTrajectoryParams(
                muzzleVelocityMps = 800f,
                ballisticCoefficientG1 = 0.5f,
                zeroDistance = 100f,
                unitSystem = MeasurementUnitSystem.METRIC,
                customDistances = listOf(100_000f)
            )
        )
    }
}
