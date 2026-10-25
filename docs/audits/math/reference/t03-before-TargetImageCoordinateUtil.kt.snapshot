package com.eli.ballisticspec.ui.target.util

import androidx.compose.ui.geometry.Offset

data class TargetImageDrawBounds(
    val scale: Float,
    val drawWidth: Float,
    val drawHeight: Float,
    val left: Float,
    val top: Float
)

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
    ): TargetImageDrawBounds {
        if (bitmapWidth <= 0f || bitmapHeight <= 0f || canvasWidth <= 0f || canvasHeight <= 0f) {
            return TargetImageDrawBounds(1f, canvasWidth.coerceAtLeast(1f), canvasHeight.coerceAtLeast(1f), 0f, 0f)
        }
        val scale = minOf(canvasWidth / bitmapWidth, canvasHeight / bitmapHeight)
        val drawWidth = bitmapWidth * scale
        val drawHeight = bitmapHeight * scale
        val left = (canvasWidth - drawWidth) / 2f
        val top = 0f
        return TargetImageDrawBounds(scale, drawWidth, drawHeight, left, top)
    }

    fun canvasToNormalized(
        canvasOffset: Offset,
        bitmapWidth: Float,
        bitmapHeight: Float,
        canvasWidth: Float,
        canvasHeight: Float
    ): Offset {
        val bounds = calculateImageDrawBounds(bitmapWidth, bitmapHeight, canvasWidth, canvasHeight)
        if (bounds.drawWidth <= 0f || bounds.drawHeight <= 0f) return canvasOffset
        val normX = ((canvasOffset.x - bounds.left) / bounds.drawWidth).coerceIn(0f, 1f)
        val normY = ((canvasOffset.y - bounds.top) / bounds.drawHeight).coerceIn(0f, 1f)
        return Offset(normX, normY)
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
        val canvasX = bounds.left + normOffset.x * bounds.drawWidth
        val canvasY = bounds.top + normOffset.y * bounds.drawHeight
        return Offset(canvasX, canvasY)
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

