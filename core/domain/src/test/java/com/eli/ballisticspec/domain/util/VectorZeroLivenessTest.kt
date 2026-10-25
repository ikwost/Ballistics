package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.ZeroParameters
import org.junit.Test

/** Keep this named class out of the pre-repair run: the old zero loop is unbounded for v0 ≤ 0. */
class VectorZeroLivenessTest {
    @Test(expected = IllegalArgumentException::class, timeout = 2000)
    fun zeroMuzzleVelocityIsRejectedWithoutIntegration() {
        VectorBallisticsEngine.solveBoreVector(
            ZeroParameters(zeroDistanceMeters = 100f), 0f, DragModel.G1, 0.5f
        )
    }

    @Test(expected = IllegalArgumentException::class, timeout = 2000)
    fun negativeMuzzleVelocityIsRejectedWithoutIntegration() {
        VectorBallisticsEngine.solveBoreVector(
            ZeroParameters(zeroDistanceMeters = 100f), -50f, DragModel.G1, 0.5f
        )
    }
}
