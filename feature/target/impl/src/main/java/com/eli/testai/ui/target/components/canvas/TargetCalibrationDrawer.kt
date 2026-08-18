package com.eli.testai.ui.target.components.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.eli.testai.core.ui.toOffset
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.util.TargetImageCoordinateUtil
import com.eli.testai.ui.target.AnalysisMode
import java.util.Locale
import kotlin.math.hypot

private val SHADOW_COLOR = Color(0xBB000000)
private val PILL_BG_COLOR = Color(0xDD12131A)
private val PILL_MID_BG_COLOR = Color(0xEE12131A)
private val DASH_PATH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
private val DOT_LABEL_TEXT_STYLE = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)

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
    calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.PRECISION_RETICLE,
    showImpactNumbers: Boolean = true
) {
    if (mode != AnalysisMode.CALIBRATE_SCALE) return

    val canvasWidth = size.width
    val canvasHeight = size.height
    val bitmapW = targetBitmap?.width?.toFloat() ?: canvasWidth
    val bitmapH = targetBitmap?.height?.toFloat() ?: canvasHeight

    val p1 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP1?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)
    val p2 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP2?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)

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

    p1?.let { pos ->
        drawCalibrationDotPoint(pos = pos, style = calibrationDotStyle, color = calibrationAccentColor, shadowColor = SHADOW_COLOR)

        if (showImpactNumbers) {
            val textLayout = textMeasurer.measure(
                text = dot1Label,
                style = DOT_LABEL_TEXT_STYLE
            )
            val pillW = textLayout.size.width + 16f
            val pillH = textLayout.size.height + 6f
            val pillCenter = if (p2 != null) {
                pos - lineTangent * 56f + lineNormal * 76f
            } else {
                Offset(pos.x + 64f, pos.y - 68f)
            }
            val pillRect = Rect(pillCenter.x - pillW / 2f, pillCenter.y - pillH / 2f, pillCenter.x + pillW / 2f, pillCenter.y + pillH / 2f)
            drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = calibrationAccentColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
            drawText(textLayoutResult = textLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
        }
    }

    p2?.let { pos ->
        drawCalibrationDotPoint(pos = pos, style = calibrationDotStyle, color = calibrationAccentColor, shadowColor = SHADOW_COLOR)

        if (showImpactNumbers) {
            val textLayout = textMeasurer.measure(
                text = dot2Label,
                style = DOT_LABEL_TEXT_STYLE
            )
            val pillW = textLayout.size.width + 16f
            val pillH = textLayout.size.height + 6f
            val pillCenter = if (p1 != null) {
                pos + lineTangent * 56f + lineNormal * 76f
            } else {
                Offset(pos.x + 64f, pos.y - 68f)
            }
            val pillRect = Rect(pillCenter.x - pillW / 2f, pillCenter.y - pillH / 2f, pillCenter.x + pillW / 2f, pillCenter.y + pillH / 2f)
            drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = calibrationAccentColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
            drawText(textLayoutResult = textLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
        }
    }

    if (p1 != null && p2 != null) {
        drawLine(color = SHADOW_COLOR, start = p1, end = p2, strokeWidth = 5f, pathEffect = DASH_PATH_EFFECT)
        drawLine(color = calibrationAccentColor, start = p1, end = p2, strokeWidth = 3f, pathEffect = DASH_PATH_EFFECT)

        if (showImpactNumbers) {
            val unitStr = if (calibration.unit == MeasurementUnit.CENTIMETERS) "cm" else "in"
            val lengthStr = if (calibration.referenceLength % 1f == 0f) {
                calibration.referenceLength.toInt().toString()
            } else {
                String.format(Locale.US, "%.2f", calibration.referenceLength).trimEnd('0').trimEnd('.')
            }
            val scaleText = "$lengthStr $unitStr"

            val offsetDist = 56f
            val scaleMid = Offset(
                (p1.x + p2.x) / 2f + lineNormal.x * offsetDist,
                (p1.y + p2.y) / 2f + lineNormal.y * offsetDist
            )
            val textLayout = textMeasurer.measure(
                text = scaleText,
                style = TextStyle(color = calibrationAccentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            )

            val bwMid = textLayout.size.width + 24f
            val bhMid = textLayout.size.height + 12f
            val rectMid = Rect(scaleMid.x - bwMid / 2f, scaleMid.y - bhMid / 2f, scaleMid.x + bwMid / 2f, scaleMid.y + bhMid / 2f)

            drawRoundRect(color = PILL_MID_BG_COLOR, topLeft = rectMid.topLeft, size = rectMid.size, cornerRadius = CornerRadius(10f, 10f))
            drawRoundRect(color = calibrationAccentColor, topLeft = rectMid.topLeft, size = rectMid.size, cornerRadius = CornerRadius(10f, 10f), style = Stroke(width = 2.0f))
            drawText(
                textLayoutResult = textLayout,
                topLeft = Offset(rectMid.left + 12f, rectMid.top + 6f)
            )
        }
    }
}

