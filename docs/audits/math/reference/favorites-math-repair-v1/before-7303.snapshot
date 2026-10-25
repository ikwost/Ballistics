package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

/** Centered-canvas bounds for framework viewport sizes and the existing zoom range. */
internal fun clampTargetCanvasPan(pan: Offset, canvasSize: Size, zoomScale: Float): Offset {
    if (zoomScale <= 1f) return Offset.Zero
    val maxPanX = (canvasSize.width * (zoomScale - 1f)) / 2f
    val maxPanY = (canvasSize.height * (zoomScale - 1f)) / 2f
    return Offset(
        pan.x.coerceIn(-maxPanX, maxPanX),
        pan.y.coerceIn(-maxPanY, maxPanY)
    )
}
