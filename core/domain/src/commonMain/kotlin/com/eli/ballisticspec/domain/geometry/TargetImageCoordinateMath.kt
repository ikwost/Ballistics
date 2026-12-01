package com.eli.ballisticspec.domain.geometry

import com.eli.ballisticspec.ui.target.util.TargetImageDrawBounds

/** Aspect-fit photo transforms with horizontal centering and top alignment. */
object TargetImageCoordinateMath {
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
        return TargetImageDrawBounds(scale, drawWidth, drawHeight, (canvasWidth - drawWidth) / 2f, 0f)
    }

    /** Inline construction lets Android return a Compose Offset directly. */
    inline fun <T> canvasToNormalized(
        x: Float,
        y: Float,
        bounds: TargetImageDrawBounds,
        point: (Float, Float) -> T
    ): T = point(
        ((x - bounds.left) / bounds.drawWidth).coerceIn(0f, 1f),
        ((y - bounds.top) / bounds.drawHeight).coerceIn(0f, 1f)
    )

    inline fun <T> normalizedToCanvas(
        x: Float,
        y: Float,
        bounds: TargetImageDrawBounds,
        point: (Float, Float) -> T
    ): T = point(
        bounds.left + x * bounds.drawWidth,
        bounds.top + y * bounds.drawHeight
    )
}
