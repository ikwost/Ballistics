package com.eli.ballisticspec.domain.geometry

import com.eli.ballisticspec.core.model.WezConfidenceEllipse
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WezEllipseGeometryContractTest {

    private fun ellipse(
        major: Float = 20f,
        minor: Float = 5f,
        tilt: Float = 30f
    ) = WezConfidenceEllipse(
        confidencePercent = 95,
        semiMajorAxisCm = major,
        semiMinorAxisCm = minor,
        tiltAngleDegrees = tilt
    )

    @Test
    fun compensatedCentroidPreservesCancellationAndPermutationSymmetry() {
        val forward = WezEllipseGeometry.validatedCentroid(floatArrayOf(1e7f, 1f, -1e7f, 1f, 3f, -2f))
        val reversed = WezEllipseGeometry.validatedCentroid(floatArrayOf(3f, -2f, -1e7f, 1f, 1e7f, 1f))
        assertNotNull(forward)
        assertNotNull(reversed)
        assertEquals(1.0, forward.xCm, 1e-12)
        assertEquals(0.0, forward.yCm, 1e-12)
        assertEquals(forward, reversed)
    }

    @Test
    fun malformedOrNonFinitePackedArraysYieldNullCentroid() {
        assertNull(WezEllipseGeometry.validatedCentroid(floatArrayOf()))
        assertNull(WezEllipseGeometry.validatedCentroid(floatArrayOf(1f, 2f, 3f)))
        assertNull(WezEllipseGeometry.validatedCentroid(floatArrayOf(Float.NaN, 1f)))
        assertNull(WezEllipseGeometry.validatedCentroid(floatArrayOf(1f, Float.POSITIVE_INFINITY)))
    }

    @Test
    fun projectEllipseNormalizesAnglesHandlesRankOneAndRejectsRankZeroOrInvalidInputs() {
        val centroid = WezScatterCentroid(2.0, -3.0)
        val p = WezEllipseGeometry.projectEllipse(
            centroid = centroid,
            ellipse = ellipse(major = 10f, minor = 4f, tilt = 150f),
            originX = 100.0,
            originY = 200.0,
            pixelsPerCm = 2.0
        )
        assertNotNull(p)
        assertEquals(104f, p.centerX, 1e-4f)
        assertEquals(206f, p.centerY, 1e-4f)
        assertEquals(40f, p.fullWidthPx, 1e-4f)
        assertEquals(16f, p.fullHeightPx, 1e-4f)
        assertEquals(-20f, p.localLeft, 1e-4f)
        assertEquals(-8f, p.localTop, 1e-4f)
        // 150 deg wraps to -30 deg physical -> canvas angle +30 deg.
        assertEquals(30f, p.canvasAngleDeg, 1e-4f)
        assertFalse(p.isLine)

        val ninety = WezEllipseGeometry.projectEllipse(
            centroid = centroid,
            ellipse = ellipse(tilt = 90f),
            originX = 0.0,
            originY = 0.0,
            pixelsPerCm = 1.0
        )
        assertNotNull(ninety)
        assertEquals(90f, ninety.canvasAngleDeg, 1e-4f)

        val rankOne = WezEllipseGeometry.projectEllipse(
            centroid = WezScatterCentroid(0.0, 0.0),
            ellipse = ellipse(major = 10f, minor = 0f, tilt = 0f),
            originX = 50.0,
            originY = 50.0,
            pixelsPerCm = 3.0
        )
        assertNotNull(rankOne)
        assertTrue(rankOne.isLine)
        assertEquals(20f, rankOne.lineStartX, 1e-4f)
        assertEquals(80f, rankOne.lineEndX, 1e-4f)

        assertNull(
            WezEllipseGeometry.projectEllipse(
                centroid = centroid,
                ellipse = ellipse(major = 0f, minor = 0f),
                originX = 100.0,
                originY = 100.0,
                pixelsPerCm = 2.0
            )
        )
        assertNull(
            WezEllipseGeometry.projectEllipse(
                centroid = centroid,
                ellipse = ellipse(major = 2f, minor = 5f),
                originX = 100.0,
                originY = 100.0,
                pixelsPerCm = 2.0
            )
        )
        assertNull(
            WezEllipseGeometry.projectEllipse(
                centroid = centroid,
                ellipse = ellipse(),
                originX = 100.0,
                originY = 100.0,
                pixelsPerCm = 0.0
            )
        )
        assertNull(
            WezEllipseGeometry.projectEllipse(
                centroid = WezScatterCentroid(Float.MAX_VALUE.toDouble(), 0.0),
                ellipse = ellipse(),
                originX = 0.0,
                originY = 0.0,
                pixelsPerCm = 2.0
            )
        )
        assertTrue(abs(p.lineEndX - p.lineStartX) > 0f)
    }
}
