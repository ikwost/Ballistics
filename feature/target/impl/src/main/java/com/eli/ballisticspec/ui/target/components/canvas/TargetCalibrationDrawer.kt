package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.ui.toOffset
import com.eli.ballisticspec.ui.target.util.TargetImageCoordinateUtil
import com.eli.ballisticspec.ui.target.util.TargetZoomMetrics
import java.util.Locale
import kotlin.math.hypot

private val DASH_PATH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)

/**
 * Draws the scale calibration baseline, reference dots (P1, P2), and distance badge on canvas.
 */
fun DrawScope.drawCalibrationOverlay(
    mode: AnalysisMode,
    targetBitmap: ImageBitmap?,
    calibration: TargetCalibration,
    calibrationAccentColor: Color,
    textMeasurer: TextMeasurer,
    dot1Label: String = "Dot 1",
    dot2Label: String = "Dot 2",
    calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.CALIPER_ARROW,
    showImpactNumbers: Boolean = true,
    isDragging: Boolean = false,
    zoomScale: Float = 1.0f
) {
    if (mode != AnalysisMode.CALIBRATE_SCALE) return

    val metrics = TargetZoomMetrics.of(zoomScale)
    val dotScale = metrics.dotScale
    val shouldShowBadges = showImpactNumbers && !isDragging

    val canvasWidth = size.width
    val canvasHeight = size.height
    val bitmapW = targetBitmap?.width?.toFloat() ?: canvasWidth
    val bitmapH = targetBitmap?.height?.toFloat() ?: canvasHeight

    val p1 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP1?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)
    val p2 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP2?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)

    val dirP1 = if (p1 != null && p2 != null) Offset(p2.x - p1.x, p2.y - p1.y) else Offset(1f, 0f)
    val dirP2 = if (p1 != null && p2 != null) Offset(p1.x - p2.x, p1.y - p2.y) else Offset(-1f, 0f)

    val (lineTangent, lineNormal) = if (p1 != null && p2 != null) {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val tx = dx / len
        val ty = dy / len
        var nx = -ty
        var ny = tx
        if (ny > 0f) {
            nx = -nx
            ny = -ny
        }
        Pair(Offset(nx, ny), Offset(tx, ty))
    } else {
        Pair(Offset(0f, -1f), Offset(1f, 0f))
    }

    val badgeClearance = (42f * dotScale) + metrics.screenPxToCanvas(18f)
    val labelFontSize = metrics.badgeFontSize(11f)

    p1?.let { pos ->
        drawCalibrationDotPoint(pos = pos, style = calibrationDotStyle, color = calibrationAccentColor, shadowColor = CANVAS_SHADOW_COLOR, scale = dotScale, direction = dirP1)

        if (shouldShowBadges) {
            val pillCenter = if (p2 != null) {
                pos - lineTangent * metrics.screenPxToCanvas(16f) + lineNormal * badgeClearance
            } else {
                Offset(pos.x + metrics.screenPxToCanvas(32f), pos.y - badgeClearance)
            }
            drawCanvasPillBadge(
                center = pillCenter,
                text = dot1Label,
                textMeasurer = textMeasurer,
                fontSize = labelFontSize,
                borderColor = calibrationAccentColor,
                metrics = metrics
            )
        }
    }

    p2?.let { pos ->
        drawCalibrationDotPoint(pos = pos, style = calibrationDotStyle, color = calibrationAccentColor, shadowColor = CANVAS_SHADOW_COLOR, scale = dotScale, direction = dirP2)

        if (shouldShowBadges) {
            val pillCenter = if (p1 != null) {
                pos + lineTangent * metrics.screenPxToCanvas(16f) + lineNormal * badgeClearance
            } else {
                Offset(pos.x + metrics.screenPxToCanvas(32f), pos.y - badgeClearance)
            }
            drawCanvasPillBadge(
                center = pillCenter,
                text = dot2Label,
                textMeasurer = textMeasurer,
                fontSize = labelFontSize,
                borderColor = calibrationAccentColor,
                metrics = metrics
            )
        }
    }

    if (p1 != null && p2 != null) {
        val dashEffect = if (dotScale < 0.99f) PathEffect.dashPathEffect(floatArrayOf(16f * dotScale, 12f * dotScale), 0f) else DASH_PATH_EFFECT
        drawLine(color = CANVAS_SHADOW_COLOR, start = p1, end = p2, strokeWidth = (5f * dotScale).coerceAtLeast(1.2f), pathEffect = dashEffect)
        drawLine(color = calibrationAccentColor, start = p1, end = p2, strokeWidth = (3f * dotScale).coerceAtLeast(0.8f), pathEffect = dashEffect)

        if (shouldShowBadges) {
            val unitStr = if (calibration.unit == MeasurementUnit.CENTIMETERS) "cm" else "in"
            val lengthStr = if (calibration.referenceLength % 1f == 0f) {
                calibration.referenceLength.toInt().toString()
            } else {
                String.format(Locale.US, "%.2f", calibration.referenceLength).trimEnd('0').trimEnd('.')
            }
            val scaleText = "$lengthStr $unitStr"

            val offsetDist = metrics.screenPxToCanvas(36f)
            val scaleMid = Offset(
                (p1.x + p2.x) / 2f + lineNormal.x * offsetDist,
                (p1.y + p2.y) / 2f + lineNormal.y * offsetDist
            )

            drawCanvasPillBadge(
                center = scaleMid,
                text = scaleText,
                textMeasurer = textMeasurer,
                textColor = calibrationAccentColor,
                fontSize = metrics.badgeFontSize(12f),
                borderColor = calibrationAccentColor,
                metrics = metrics,
                backgroundColor = CANVAS_PILL_MID_BG_COLOR,
                padH = metrics.screenPxToCanvas(12f),
                padV = metrics.screenPxToCanvas(5f),
                cornerRadius = metrics.screenPxToCanvas(8f).coerceAtLeast(2f),
                strokeWidth = metrics.screenPxToCanvas(1.5f).coerceAtLeast(0.8f)
            )
        }
    }
}
