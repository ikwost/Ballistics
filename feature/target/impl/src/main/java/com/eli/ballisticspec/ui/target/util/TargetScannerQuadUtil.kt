package com.eli.ballisticspec.ui.target.util

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.geometry.PerspectiveQuadMath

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
    ): UiPerspectiveQuad =
        PerspectiveQuadMath.createDefaultQuad(canvasWidth, canvasHeight, bitmapWidth, bitmapHeight, ::UiPerspectiveQuad)

    fun isConvexQuad(quad: UiPerspectiveQuad): Boolean =
        PerspectiveQuadMath.isConvexQuad(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
}
