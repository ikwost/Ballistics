package com.eli.testai.domain.util

import androidx.compose.ui.geometry.Offset
import com.eli.testai.ui.target.util.TargetImageCoordinateUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TargetImageCoordinateUtilTest {

    @Test
    fun `calculateImageDrawBounds calculates scale and centered offsets correctly`() {
        val bounds = TargetImageCoordinateUtil.calculateImageDrawBounds(
            bitmapWidth = 1000f,
            bitmapHeight = 500f,
            canvasWidth = 1000f,
            canvasHeight = 1000f
        )

        assertEquals(1f, bounds.scale, 0.01f) // canvasWidth / bitmapWidth = 1.0, limited by width
        assertEquals(1000f, bounds.drawWidth, 0.01f)
        assertEquals(500f, bounds.drawHeight, 0.01f)
        assertEquals(0f, bounds.left, 0.01f)
        assertEquals(0f, bounds.top, 0.01f)
    }

    @Test
    fun `canvasToNormalized converts canvas offsets to normalized 0_0 to 1_0 space`() {
        val canvasOffset = Offset(500f, 250f)
        val normalized = TargetImageCoordinateUtil.canvasToNormalized(
            canvasOffset = canvasOffset,
            bitmapWidth = 1000f,
            bitmapHeight = 500f,
            canvasWidth = 1000f,
            canvasHeight = 1000f
        )

        assertEquals(0.5f, normalized.x, 0.01f)
        assertEquals(0.5f, normalized.y, 0.01f)
    }

    @Test
    fun `normalizedToCanvas converts normalized coordinates back to canvas screen space`() {
        val normalized = Offset(0.5f, 0.5f)
        val canvasOffset = TargetImageCoordinateUtil.normalizedToCanvas(
            normOffset = normalized,
            bitmapWidth = 1000f,
            bitmapHeight = 500f,
            canvasWidth = 1000f,
            canvasHeight = 1000f
        )

        assertEquals(500f, canvasOffset.x, 0.01f)
        assertEquals(250f, canvasOffset.y, 0.01f)
    }

    @Test
    fun `normalizedToCanvasOrNull returns null when input offset is null`() {
        val result = TargetImageCoordinateUtil.normalizedToCanvasOrNull(
            normOffset = null,
            bitmapWidth = 1000f,
            bitmapHeight = 500f,
            canvasWidth = 1000f,
            canvasHeight = 1000f
        )
        assertNull(result)

        val nonNullResult = TargetImageCoordinateUtil.normalizedToCanvasOrNull(
            normOffset = Offset(0.5f, 0.5f),
            bitmapWidth = 1000f,
            bitmapHeight = 500f,
            canvasWidth = 1000f,
            canvasHeight = 1000f
        )
        assertNotNull(nonNullResult)
    }
}
