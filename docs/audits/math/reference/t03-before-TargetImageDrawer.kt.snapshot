package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Draws the target image bitmap centered and scaled within the available canvas bounds.
 */
fun DrawScope.drawTargetImage(targetBitmap: ImageBitmap) {
    val canvasWidth = size.width
    val canvasHeight = size.height
    val imageWidth = targetBitmap.width.toFloat()
    val imageHeight = targetBitmap.height.toFloat()
    val scale = minOf(canvasWidth / imageWidth, canvasHeight / imageHeight)

    val drawWidth = (imageWidth * scale).toInt()
    val drawHeight = (imageHeight * scale).toInt()
    val left = ((canvasWidth - drawWidth) / 2f).toInt()
    val top = 0

    drawImage(
        image = targetBitmap,
        dstOffset = IntOffset(left, top),
        dstSize = IntSize(drawWidth, drawHeight)
    )
}

