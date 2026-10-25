package com.eli.ballisticspec.feature.sniper.ui

import org.junit.Assert.*
import org.junit.Test

/** Fixed software clock convention: 12/top, 3/right, 6/bottom, 9/left. */
class WindClockMathTest {
    private fun point(x: Float, y: Float) = WindClockMath.clockHourFromPoint(x, y, 80f, 80f)
    @Test fun topIsTwelve() { assertEquals(12f, point(80f, 8f)!!, 0f) }
    @Test fun rightIsThree() { assertEquals(3f, point(152f, 80f)!!, 0f) }
    @Test fun bottomIsSix() { assertEquals(6f, point(80f, 152f)!!, 0f) }
    @Test fun leftIsNine() { assertEquals(9f, point(8f, 80f)!!, 0f) }
    @Test fun oneDegreeIsNotClamped() {
        // Frozen 1 degree direction, Float coordinates; 72px radial distance.
        assertEquals(1.0 / 30.0, point(81.25657f, 8.010963f)!!.toDouble(), 2e-7)
    }
    @Test fun exactCenterHasNoDirection() { assertNull(point(80f, 80f)) }
    @Test fun nonfinitePointHasNoDirection() { assertNull(point(Float.NaN, 8f)) }
    @Test fun infinitePointHasNoDirection() { assertNull(point(Float.POSITIVE_INFINITY, 8f)) }
    @Test fun positiveWholeTurnsAreHeadwind() { assertEquals(0f, WindClockMath.clockToDegrees(24f), 0f) }
    @Test fun negativeHourWrapsClockwise() { assertEquals(330f, WindClockMath.clockToDegrees(-1f), 0f) }
    @Test fun maximumFiniteClockIsHeadwind() { assertEquals(0f, WindClockMath.clockToDegrees(Float.MAX_VALUE), 0f) }
    @Test fun precedingMaximumClockHasEightHourRemainder() { assertEquals(240f, WindClockMath.clockToDegrees(Math.nextDown(Float.MAX_VALUE)), 0f) }
    @Test fun negativePrecedingMaximumClockHasFourHourRemainder() { assertEquals(120f, WindClockMath.clockToDegrees(-Math.nextDown(Float.MAX_VALUE)), 0f) }
    @Test fun positiveSubnormalDirectionSurvives() {
        assertEquals(30, WindClockMath.clockToDegrees(Float.MIN_VALUE).toRawBits())
    }
}
