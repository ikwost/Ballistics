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
    val bitmap = targetBitmap ?: return
    if (!canvasWidth.isFinite() || !canvasHeight.isFinite() || canvasWidth <= 0f || canvasHeight <= 0f) return
    if (!calibration.referenceLength.isFinite() || calibration.referenceLength <= 0f) return
    val p1 = calibration.referenceP1 ?: return
    val p2 = calibration.referenceP2 ?: return
    if (!p1.x.isFinite() || !p1.y.isFinite() || !p2.x.isFinite() || !p2.y.isFinite()) return
    val bitmapW = bitmap.width.toFloat()
    val bitmapH = bitmap.height.toFloat()

    val p1Dot = TargetImageCoordinateUtil.normalizedToCanvas(p1.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)
    val p2Dot = TargetImageCoordinateUtil.normalizedToCanvas(p2.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)
    if (!p1Dot.x.isFinite() || !p1Dot.y.isFinite() || !p2Dot.x.isFinite() || !p2Dot.y.isFinite()) return

    val dist = hypot((p2Dot.x - p1Dot.x).toDouble(), (p2Dot.y - p1Dot.y).toDouble()).toFloat()
    if (!dist.isFinite() || dist <= 0f) return
    val gridSpacing = dist / calibration.referenceLength
    if (!gridSpacing.isFinite() || gridSpacing <= 0f || gridSpacing * zoomScale < 10f) return
    val startX = ((p1Dot.x % gridSpacing) + gridSpacing) % gridSpacing
    val startY = ((p1Dot.y % gridSpacing) + gridSpacing) % gridSpacing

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
