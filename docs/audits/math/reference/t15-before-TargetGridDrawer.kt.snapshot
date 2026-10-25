package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.ui.toOffset
import com.eli.ballisticspec.ui.target.util.TargetImageCoordinateUtil
import com.eli.ballisticspec.ui.target.util.TargetZoomMetrics
import kotlin.math.hypot

private val SHADOW_COLOR = Color(0x44000000)

/**
 * Draws physical target scale grid lines over the target canvas based on calibration scale.
 */
fun DrawScope.drawPhysicalTargetGrid(
    targetBitmap: ImageBitmap?,
    calibration: TargetCalibration,
    showTargetGrid: Boolean,
    gridTertiaryColor: Color,
    zoomScale: Float = 1.0f
) {
    if (!showTargetGrid) return
    val canvasWidth = size.width
    val canvasHeight = size.height
    val bitmapW = targetBitmap?.width?.toFloat() ?: canvasWidth
    val bitmapH = targetBitmap?.height?.toFloat() ?: canvasHeight

    val p1Dot = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP1?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)
    val p2Dot = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP2?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)

    val (gridSpacing, startX, startY) = if (p1Dot != null && p2Dot != null && calibration.referenceLength > 0f) {
        val dist = hypot((p2Dot.x - p1Dot.x).toDouble(), (p2Dot.y - p1Dot.y).toDouble()).toFloat()
        val spacing = (dist / calibration.referenceLength).coerceAtLeast(10f)
        val offsetX = ((p1Dot.x % spacing) + spacing) % spacing
        val offsetY = ((p1Dot.y % spacing) + spacing) % spacing
        Triple(spacing, offsetX, offsetY)
    } else if (p1Dot != null) {
        val spacing = 100f
        val offsetX = ((p1Dot.x % spacing) + spacing) % spacing
        val offsetY = ((p1Dot.y % spacing) + spacing) % spacing
        Triple(spacing, offsetX, offsetY)
    } else {
        Triple(100f, 0f, 0f)
    }

    val metrics = TargetZoomMetrics.of(zoomScale)
    val minorGridColor = gridTertiaryColor.copy(alpha = 0.47f)
    val majorGridColor = gridTertiaryColor.copy(alpha = 0.80f)
    val majorStroke = (1.8f * metrics.strokeScale).coerceAtLeast(0.6f)
    val minorStroke = (1.0f * metrics.strokeScale).coerceAtLeast(0.4f)

    var stepX = 0
    var x = startX
    while (x <= canvasWidth) {
        val isMajor = stepX % 5 == 0
        val strokeW = if (isMajor) majorStroke else minorStroke
        val lineColor = if (isMajor) majorGridColor else minorGridColor

        val startShadow = Offset(x + 1f * metrics.strokeScale, 0f)
        val endShadow = Offset(x + 1f * metrics.strokeScale, canvasHeight)
        val startLine = Offset(x, 0f)
        val endLine = Offset(x, canvasHeight)

        drawLine(color = SHADOW_COLOR, start = startShadow, end = endShadow, strokeWidth = strokeW)
        drawLine(color = lineColor, start = startLine, end = endLine, strokeWidth = strokeW)

        x += gridSpacing
        stepX++
    }

    var stepY = 0
    var y = startY
    while (y <= canvasHeight) {
        val isMajor = stepY % 5 == 0
        val strokeW = if (isMajor) majorStroke else minorStroke
        val lineColor = if (isMajor) majorGridColor else minorGridColor

        val startShadow = Offset(0f, y + 1f * metrics.strokeScale)
        val endShadow = Offset(canvasWidth, y + 1f * metrics.strokeScale)
        val startLine = Offset(0f, y)
        val endLine = Offset(canvasWidth, y)

        drawLine(color = SHADOW_COLOR, start = startShadow, end = endShadow, strokeWidth = strokeW)
        drawLine(color = lineColor, start = startLine, end = endLine, strokeWidth = strokeW)

        y += gridSpacing
        stepY++
    }
}
