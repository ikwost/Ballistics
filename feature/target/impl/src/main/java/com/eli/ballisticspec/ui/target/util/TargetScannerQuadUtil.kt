package com.eli.ballisticspec.ui.target.util

import com.eli.ballisticspec.core.model.PointF

data class UiPerspectiveQuad(
    val topLeft: PointF,
    val topRight: PointF,
    val bottomRight: PointF,
    val bottomLeft: PointF
)

object TargetScannerQuadUtil {

    fun createDefaultQuad(
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int = 1000,
        bitmapHeight: Int = 1000
    ): UiPerspectiveQuad {
        val scale = minOf(canvasWidth / bitmapWidth.toFloat(), canvasHeight / bitmapHeight.toFloat())
        val drawWidth = bitmapWidth * scale
        val drawHeight = bitmapHeight * scale
        val left = (canvasWidth - drawWidth) / 2f
        val top = 0f

        val insetX = drawWidth * 0.1f
        val insetY = drawHeight * 0.1f

        return UiPerspectiveQuad(
            topLeft = PointF(left + insetX, top + insetY),
            topRight = PointF(left + drawWidth - insetX, top + insetY),
            bottomRight = PointF(left + drawWidth - insetX, top + drawHeight - insetY),
            bottomLeft = PointF(left + insetX, top + drawHeight - insetY)
        )
    }

    fun isConvexQuad(quad: UiPerspectiveQuad): Boolean {
        val p0 = quad.topLeft
        val p1 = quad.topRight
        val p2 = quad.bottomRight
        val p3 = quad.bottomLeft

        val cp0 = (p1.x - p0.x) * (p2.y - p1.y) - (p1.y - p0.y) * (p2.x - p1.x)
        val cp1 = (p2.x - p1.x) * (p3.y - p2.y) - (p2.y - p1.y) * (p3.x - p2.x)
        val cp2 = (p3.x - p2.x) * (p0.y - p3.y) - (p3.y - p2.y) * (p0.x - p3.x)
        val cp3 = (p0.x - p3.x) * (p1.y - p0.y) - (p0.y - p3.y) * (p1.x - p0.x)

        val allPositive = cp0 > 0 && cp1 > 0 && cp2 > 0 && cp3 > 0
        val allNegative = cp0 < 0 && cp1 < 0 && cp2 < 0 && cp3 < 0

        return allPositive || allNegative
    }
}
