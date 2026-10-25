package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Frozen STRICT DOP853/Brent model fixtures; engineering bounds, not field accuracy. */
class BallisticTrajectoryNearZeroReferenceTest {
    @Test fun metric100MetreFixture() = verify(100f, false, 46.14285850860951, 73.25863457494908, .006214452964708696, 1.0)
    @Test fun metric200MetreFixture() = verify(200f, false, 22.134197351498173, 113.13592705890942, .07208196919615474, .25)
    @Test fun imperial100MetreEquivalent() = verify(100f, true, 46.14285850860951, 73.25863457494908, .006214452964708696, 1.0)
    @Test fun imperial200MetreEquivalent() = verify(200f, true, 22.134197351498173, 113.13592705890942, .07208196919615474, .25)
    private fun verify(metres: Float, imperial: Boolean, near: Double, apex: Double, height: Double, nearBound: Double) {
        val requested = if (imperial) (metres / .9144).toFloat() else metres
        val result = BallisticTrajectoryMath.calculateTrajectory(BallisticTrajectoryParams(
            muzzleVelocityMps=800f, ballisticCoefficientG1=.5f, sightHeightInches=1.5f,
            zeroDistance=requested, unitSystem=if (imperial) MeasurementUnitSystem.IMPERIAL else MeasurementUnitSystem.METRIC))
        val distanceScale = if (imperial) .9144 else 1.0
        val heightScale = if (imperial) .0254 else .01
        assertNotNull(result.nearZeroDistance)
        assertEquals("near", near / distanceScale, result.nearZeroDistance!!.toDouble(), nearBound / distanceScale)
        assertEquals("apex distance", apex / distanceScale, result.apexDistance.toDouble(), 1.0 / distanceScale)
        assertEquals("apex height", height / heightScale, result.apexHeightDeviation.toDouble(), .002 / heightScale)
        val zero = result.points.single { it.isZeroDistance }
        assertEquals("far ordinate", 0.0, if (imperial) zero.deviationInches.toDouble() else zero.deviationCm.toDouble(), .002 / heightScale)
        assertEquals(requested.toRawBits(), result.farZeroDistance.toRawBits())
        assertEquals(requested.toRawBits(), zero.distance.toRawBits())
    }
}
