package com.eli.ballisticspec.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BallisticTrajectoryNearZeroInterpolationTest {
    private fun crossing(px: Float, py: Float, x: Float, y: Float, far: Float = 100f) =
        BallisticTrajectoryMath.nearZeroCrossingMeters(px, py, x, y, far)

    @Test fun interpolatesAscendingCrossing() {
        assertEquals(10.8f, crossing(10f, -.2f, 12f, .3f)!!, .000001f)
    }
    @Test fun exactCurrentLosReturnsCurrentDistance() {
        assertEquals(12f, crossing(10f, -.2f, 12f, 0f)!!, 0f)
    }
    @Test fun sameSideHasNoCrossing() {
        assertNull(crossing(10f, -.2f, 12f, -.1f))
        assertNull(crossing(10f, .1f, 12f, .2f))
    }
    @Test fun descendingCrossingIsUnavailable() { assertNull(crossing(10f, .2f, 12f, -.3f)) }
    @Test fun startingOnLosIsNotNearCrossing() { assertNull(crossing(10f, 0f, 12f, .3f)) }
    @Test fun stationaryAndBackwardDistanceAreUnavailable() {
        assertNull(crossing(12f, -.2f, 12f, .3f))
        assertNull(crossing(13f, -.2f, 12f, .3f))
    }
    @Test fun everyNonfiniteInputIsUnavailable() {
        for (bad in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertNull("previousX=$bad", crossing(bad, -.2f, 12f, .3f))
            assertNull("previousY=$bad", crossing(10f, bad, 12f, .3f))
            assertNull("currentX=$bad", crossing(10f, -.2f, bad, .3f))
            assertNull("currentY=$bad", crossing(10f, -.2f, 12f, bad))
            assertNull("farZero=$bad", crossing(10f, -.2f, 12f, .3f, bad))
        }
    }
    @Test fun degenerateOrdinateIsUnavailable() { assertNull(crossing(10f, 0f, 12f, 0f)) }
    @Test fun lowerBoundIsStrictAtRepresentedCrossing() {
        assertNull(crossing(0f, -1f, 1f, 1f))
        assertNull(crossing(0f, -1f, .8f, 1f))
    }
    @Test fun upperBoundIsStrictAtRepresentedCrossing() {
        assertNull(crossing(98f, -1f, 100f, 1f))
        assertNull(crossing(99f, -1f, 101f, 1f))
    }
    @Test fun eligibleEndpointDoesNotAdmitCrossingBelowLowerBound() {
        assertNull(crossing(0f, -1f, 1f, 3f))
    }
    @Test fun endpointBeyondUpperBoundStillAllowsInteriorCrossing() {
        assertEquals(98.5f, crossing(98f, -1f, 100f, 3f)!!, 0f)
    }
    @Test fun finiteOrdinateDifferenceOverflowUsesPromotedArithmetic() {
        assertEquals(11f, crossing(10f, -Float.MAX_VALUE, 12f, Float.MAX_VALUE)!!, 0f)
    }
    @Test fun finiteDistanceDifferenceOverflowUsesPromotedArithmetic() {
        assertEquals(1.0e38f, crossing(-3.0e38f, -2f, 3.0e38f, 1f, Float.MAX_VALUE)!!, 0f)
    }
}
