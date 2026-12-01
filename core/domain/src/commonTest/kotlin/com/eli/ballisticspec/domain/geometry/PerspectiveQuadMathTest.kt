package com.eli.ballisticspec.domain.geometry

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PerspectiveQuadMathTest {
    @Test
    fun cropCornersFollowHorizontallyCenteredTopAlignedPhoto() {
        val quad = PerspectiveQuadMath.createDefaultQuad(200f, 100f, 100, 100, ::PerspectiveQuad)
        assertEquals(PerspectiveQuad(PointF(60f, 10f), PointF(140f, 10f), PointF(140f, 90f), PointF(60f, 90f)), quad)
        val mapped = PerspectiveQuadMath.canvasToBitmapQuad(quad, 200f, 100f, 100, 100)
        assertEquals(PerspectiveQuad(PointF(10f, 10f), PointF(90f, 10f), PointF(90f, 90f), PointF(10f, 90f)), mapped)
    }

    @Test
    fun handlesBothWindingsAndRejectsClippingThatCollapsesTheQuad() {
        val square = PerspectiveQuad(PointF(0f, 0f), PointF(10f, 0f), PointF(10f, 10f), PointF(0f, 10f))
        assertTrue(PerspectiveQuadMath.isConvexQuad(square.topLeft, square.topRight, square.bottomRight, square.bottomLeft))
        assertTrue(PerspectiveQuadMath.isConvexQuad(square.topLeft, square.bottomLeft, square.bottomRight, square.topRight))
        assertFalse(PerspectiveQuadMath.isConvexQuad(square.topLeft, square.bottomRight, square.topRight, square.bottomLeft))
        assertFailsWith<IllegalArgumentException> {
            PerspectiveQuadMath.canvasToBitmapQuad(square, 200f, 100f, 100, 100)
        }
    }

    @Test
    fun warpValidationKeepsDoublePrecisionForPositiveSubpixelCorners() {
        val delta = 1e-24f
        val tiny = PerspectiveQuad(PointF(0f, 0f), PointF(delta, 0f), PointF(delta, delta), PointF(0f, delta))
        assertFalse(PerspectiveQuadMath.isConvexQuad(tiny.topLeft, tiny.topRight, tiny.bottomRight, tiny.bottomLeft))
        PerspectiveQuadMath.requireOrderedConvexQuad(tiny)
        assertFailsWith<IllegalArgumentException> {
            PerspectiveQuadMath.requireOrderedConvexQuad(tiny.copy(topLeft = PointF(Float.NaN, 0f)))
        }
    }
}
