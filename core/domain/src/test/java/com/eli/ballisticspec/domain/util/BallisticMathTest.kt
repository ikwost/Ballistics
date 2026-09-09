package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.PointF
import org.junit.Assert.assertEquals
import org.junit.Test

class BallisticMathTest {

    @Test
    fun calculateRefPixelsPerInch_withValidPoints_returnsCorrectRatio() {
        val p1 = PointF(0f, 0f)
        val p2 = PointF(100f, 0f)
        val ratio = BallisticMath.calculateRefPixelsPerInch(p1, p2, 1.0f)
        assertEquals(100f, ratio, 0.001f)
    }

    @Test
    fun calculateRefPixelsPerInch_withZeroLength_returnsZero() {
        val p1 = PointF(0f, 0f)
        val p2 = PointF(100f, 0f)
        val ratio = BallisticMath.calculateRefPixelsPerInch(p1, p2, 0.0f)
        assertEquals(0f, ratio, 0.001f)
    }

    @Test
    fun inchesPerMOAAtDistance_at100Yards_returnsStandardMOAFactor() {
        val moaFactor = BallisticMath.inchesPerMOAAtDistance(100f)
        assertEquals(1.04719755f, moaFactor, 0.0001f)
    }

    @Test
    fun inchesPerMOAAtDistance_at200Yards_doublesMOAFactor() {
        val moaFactor = BallisticMath.inchesPerMOAAtDistance(200f)
        assertEquals(2.0943951f, moaFactor, 0.0001f)
    }

    @Test
    fun inchesPerMILAtDistance_at100Yards_returns3Point6Inches() {
        val milFactor = BallisticMath.inchesPerMILAtDistance(100f)
        assertEquals(3.6f, milFactor, 0.0001f)
    }

    @Test
    fun calculateExtremeSpread_withTwoImpacts_calculatesCorrectDistanceAndAngularSpread() {
        // 100 px = 1 inch scale at 100 yards
        val impacts = listOf(
            BulletImpact("1", PointF(0f, 0f)),
            BulletImpact("2", PointF(104.719755f, 0f))
        )
        val result = BallisticMath.calculateExtremeSpread(impacts, pixelsPerInch = 100f, distanceYards = 100f)

        assertEquals(1.04719755f, result.extremeSpreadInches, 0.001f)
        assertEquals(1.0f, result.extremeSpreadMOA, 0.001f)
        assertEquals(0, result.indexA)
        assertEquals(1, result.indexB)
    }

    @Test
    fun calculateMeanPointOfImpact_withMultipleImpacts_calculatesCenterOffset() {
        val impacts = listOf(
            BulletImpact("1", PointF(0f, 0f)),
            BulletImpact("2", PointF(100f, 0f)),
            BulletImpact("3", PointF(50f, -100f))
        )
        val center = PointF(50f, 0f)
        val mpi = BallisticMath.calculateMeanPointOfImpact(impacts, centerPoint = center, pixelsPerInch = 100f)

        assertEquals(0.0f, mpi.xInches, 0.001f)
        assertEquals(0.3333f, mpi.yInches, 0.001f) // Screen Y -100 is +100px elevation = 0.333 in at 100px/in
    }

    @Test
    fun calculateExpectedTrajectoryOffset_atNearDistance_calculatesRiseBelowSightLine() {
        // 25 yards target distance vs 100 yards zero distance with 3.6 inch sight height
        val offset = BallisticMath.calculateExpectedTrajectoryOffset(
            distanceYards = 25f,
            zeroDistanceYards = 100f,
            sightHeightInches = 3.6f
        )
        assertEquals(-2.26f, offset, 0.05f)
    }

    @Test
    fun calculateTurretClicks_withQuarterMOA_calculatesCorrectClicks() {
        val clicks = BallisticMath.calculateTurretClicks(moa = 1.0f, stepMOA = 0.25f)
        assertEquals(4, clicks)
    }

    @Test
    fun calculateMeanRadius_withEquidistantImpacts_returnsAccurateAverageRadius() {
        val impacts = listOf(
            BulletImpact("1", PointF(100f, 0f)),
            BulletImpact("2", PointF(-100f, 0f)),
            BulletImpact("3", PointF(0f, 100f)),
            BulletImpact("4", PointF(0f, -100f))
        )
        val meanRadius = BallisticMath.calculateMeanRadius(impacts, pixelsPerInch = 100f)
        assertEquals(1.0f, meanRadius, 0.001f)
    }

    @Test
    fun calculateSpreadDimensions_withRectangularGroup_returnsCorrectWidthAndHeight() {
        val impacts = listOf(
            BulletImpact("1", PointF(-50f, -100f)),
            BulletImpact("2", PointF(50f, 100f))
        )
        val (w, h) = BallisticMath.calculateSpreadDimensions(impacts, pixelsPerInch = 100f)
        assertEquals(1.0f, w, 0.001f)
        assertEquals(2.0f, h, 0.001f)
    }
}
