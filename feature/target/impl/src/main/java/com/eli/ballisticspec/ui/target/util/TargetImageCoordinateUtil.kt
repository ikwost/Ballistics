package com.eli.ballisticspec.ui.target.util

import androidx.compose.ui.geometry.Offset
import com.eli.ballisticspec.domain.geometry.TargetImageCoordinateMath

/**
 * UI/Canvas utility for converting target calibration and impact dot positions between 
 * Canvas screen space and Normalized Image Space [0.0, 1.0].
 */
object TargetImageCoordinateUtil {

    fun calculateImageDrawBounds(
        bitmapWidth: Float,
        bitmapHeight: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): TargetImageDrawBounds =
        TargetImageCoordinateMath.calculateImageDrawBounds(bitmapWidth, bitmapHeight, canvasWidth, canvasHeight)

    fun canvasToNormalized(
        canvasOffset: Offset,
        bitmapWidth: Float,
        bitmapHeight: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset {
        val bounds = calculateImageDrawBounds(bitmapWidth, bitmapHeight, canvasWidth, canvasHeight)
        if (bounds.drawWidth <= 0f || bounds.drawHeight <= 0f) return canvasOffset
        return TargetImageCoordinateMath.canvasToNormalized(canvasOffset.x, canvasOffset.y, bounds, ::Offset)
    }

    fun canvasToNormalizedPoint(
        canvasOffset: Offset,
        bitmapWidth: Float,
        bitmapHeight: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): com.eli.ballisticspec.core.model.PointF {
        val norm = canvasToNormalized(canvasOffset, bitmapWidth, bitmapHeight, canvasWidth, canvasHeight)
        return com.eli.ballisticspec.core.model.PointF(norm.x, norm.y)
    }

    fun normalizedToCanvas(
        normOffset: Offset,
        bitmapWidth: Float,
        bitmapHeight: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset {
        val bounds = calculateImageDrawBounds(bitmapWidth, bitmapHeight, canvasWidth, canvasHeight)
        return TargetImageCoordinateMath.normalizedToCanvas(normOffset.x, normOffset.y, bounds, ::Offset)
    }

    fun normalizedPointToCanvas(
        point: com.eli.ballisticspec.core.model.PointF,
        bitmapWidth: Float,
        bitmapHeight: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset {
        return normalizedToCanvas(Offset(point.x, point.y), bitmapWidth, bitmapHeight, canvasWidth, canvasHeight)
    }

    fun normalizedToCanvasOrNull(
        normOffset: Offset?,
        bitmapWidth: Float,
        bitmapHeight: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset? {
        val norm = normOffset ?: return null
        return normalizedToCanvas(norm, bitmapWidth, bitmapHeight, canvasWidth, canvasHeight)
    }

    fun normalizedPointToCanvasOrNull(
        point: com.eli.ballisticspec.core.model.PointF?,
        bitmapWidth: Float,
        bitmapHeight: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset? {
        val p = point ?: return null
        return normalizedPointToCanvas(p, bitmapWidth, bitmapHeight, canvasWidth, canvasHeight)
    }
}

