package com.eli.testai.domain.util

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerspectiveWarpUtilTest {

    @Test
    fun `createDefaultQuad generates valid centered quadrilateral with margin insets`() {
        val quad = PerspectiveWarpUtil.createDefaultQuad(
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            bitmapWidth = 1000,
            bitmapHeight = 1000
        )

        assertNotNull(quad)
        assertEquals(Offset(100f, 100f), quad.topLeft)
        assertEquals(Offset(900f, 100f), quad.topRight)
        assertEquals(Offset(900f, 900f), quad.bottomRight)
        assertEquals(Offset(100f, 900f), quad.bottomLeft)
    }

    @Test
    fun `isConvexQuad correctly identifies convex vs concave-crossed quadrilaterals`() {
        val convexQuad = PerspectiveQuad(
            topLeft = Offset(0f, 0f),
            topRight = Offset(100f, 0f),
            bottomRight = Offset(100f, 100f),
            bottomLeft = Offset(0f, 100f)
        )
        assertTrue("Standard square should be convex", PerspectiveWarpUtil.isConvexQuad(convexQuad))

        val crossedQuad = PerspectiveQuad(
            topLeft = Offset(0f, 0f),
            topRight = Offset(100f, 100f),
            bottomRight = Offset(100f, 0f), // Self-intersecting bow-tie shape
            bottomLeft = Offset(0f, 100f)
        )
        assertFalse("Crossed quad should not be convex", PerspectiveWarpUtil.isConvexQuad(crossedQuad))
    }

    @Test
    fun `canvasToBitmapQuad maps canvas screen quad into bitmap pixel space`() {
        val canvasQuad = PerspectiveQuad(
            topLeft = Offset(100f, 100f),
            topRight = Offset(900f, 100f),
            bottomRight = Offset(900f, 900f),
            bottomLeft = Offset(100f, 900f)
        )

        val bitmapQuad = PerspectiveWarpUtil.canvasToBitmapQuad(
            quad = canvasQuad,
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            bitmapWidth = 2000,
            bitmapHeight = 2000
        )

        // Scale factor canvas -> bitmap is 2000 / 1000 = 2.0
        assertEquals(Offset(200f, 200f), bitmapQuad.topLeft)
        assertEquals(Offset(1800f, 200f), bitmapQuad.topRight)
        assertEquals(Offset(1800f, 1800f), bitmapQuad.bottomRight)
        assertEquals(Offset(200f, 1800f), bitmapQuad.bottomLeft)
    }
}
