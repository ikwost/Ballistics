package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.ui.target.util.TargetImageCoordinateUtil
import kotlin.math.hypot

private val LENS_BG_COLOR = Color(0xFF10121A)
private val TITLE_TEXT_STYLE = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)

/**
 * Draws magnified loupe lens preview over the canvas when touch gesture is active.
 */
fun DrawScope.drawTouchPreviewIndicator(
    activeTouchPos: Offset?,
    targetBitmap: ImageBitmap?,
    isScannerMode: Boolean,
    mode: AnalysisMode,
    calibration: TargetCalibration,
    groups: List<ShotGroup>,
    activeGroupIndex: Int,
    calibrationAccentColor: Color,
    gridTertiaryColor: Color,
    textMeasurer: TextMeasurer,
    loupeCenterXOverride: Float? = null,
    zoomScale: Float = 1.0f,
    calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.CALIPER_ARROW,
    aimDotStyle: AimDotStyle = AimDotStyle.SCOPE_DIAMOND,
    shotDotStyle: ShotDotStyle = ShotDotStyle.RING_WITH_DOT,
    aimDotColorOverride: Color? = null,
    shotDotColorOverride: Color? = null,
    showImpactNumbers: Boolean = true
) {
    val touchPos = activeTouchPos ?: return
    val bitmap = targetBitmap ?: return

    val canvasWidth = size.width
    val canvasHeight = size.height
    if (canvasWidth <= 0f || canvasHeight <= 0f) return

    val imgW = bitmap.width.toFloat()
    val imgH = bitmap.height.toFloat()
    val displayScale = minOf(canvasWidth / imgW, canvasHeight / imgH)
    val drawW = imgW * displayScale
    val drawH = imgH * displayScale
    val imgLeft = (canvasWidth - drawW) / 2f
    val imgTop = 0f

    val bmX = (touchPos.x - imgLeft) / displayScale
    val bmY = (touchPos.y - imgTop) / displayScale

    val loupeRadius = 130f
    val loupeMargin = 24f
    val loupeCenterX = loupeCenterXOverride ?: if (touchPos.x > canvasWidth / 2f) {
        loupeRadius + loupeMargin
    } else {
        canvasWidth - loupeRadius - loupeMargin
    }
    val loupeCenterY = loupeRadius + loupeMargin
    val loupeCenter = Offset(loupeCenterX, loupeCenterY)

    val effectiveZoom = 3.0f * zoomScale.coerceAtLeast(1.0f)
    val cropW = ((loupeRadius * 2f) / displayScale) / effectiveZoom
    val cropH = ((loupeRadius * 2f) / displayScale) / effectiveZoom
    val srcX = (bmX - cropW / 2f).coerceIn(0f, (imgW - cropW).coerceAtLeast(0f)).toInt()
    val srcY = (bmY - cropH / 2f).coerceIn(0f, (imgH - cropH).coerceAtLeast(0f)).toInt()
    val srcWidth = minOf(cropW.toInt().coerceAtLeast(1), (imgW.toInt() - srcX).coerceAtLeast(1))
    val srcHeight = minOf(cropH.toInt().coerceAtLeast(1), (imgH.toInt() - srcY).coerceAtLeast(1))

    val activeGroup = groups.getOrNull(activeGroupIndex)
    val reticleColor = if (isScannerMode) {
        gridTertiaryColor
    } else {
        when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> calibrationAccentColor
            AnalysisMode.SET_AIM_POINT -> aimDotColorOverride ?: activeGroup?.let { Color(it.colorHex) } ?: calibrationAccentColor
            AnalysisMode.MARK_IMPACTS -> shotDotColorOverride ?: activeGroup?.let { Color(it.colorHex) } ?: Color(0xFFFFD600)
        }
    }

    val p1 = calibration.referenceP1
    val p2 = calibration.referenceP2
    val p1Canvas = if (mode == AnalysisMode.CALIBRATE_SCALE) TargetImageCoordinateUtil.normalizedPointToCanvasOrNull(p1, imgW, imgH, canvasWidth, canvasHeight) else null
    val p2Canvas = if (mode == AnalysisMode.CALIBRATE_SCALE) TargetImageCoordinateUtil.normalizedPointToCanvasOrNull(p2, imgW, imgH, canvasWidth, canvasHeight) else null
    val isP1Touch = p1Canvas != null && hypot((touchPos.x - p1Canvas.x).toDouble(), (touchPos.y - p1Canvas.y).toDouble()) < 96f
    val isP2Touch = p2Canvas != null && hypot((touchPos.x - p2Canvas.x).toDouble(), (touchPos.y - p2Canvas.y).toDouble()) < 96f

    val contextTitle = if (isScannerMode) {
        "Corner Align"
    } else {
        when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> {
                if (isP1Touch) {
                    "Dot 1"
                } else if (isP2Touch) {
                    "Dot 2"
                } else if (p1 == null) {
                    "Set Dot 1"
                } else {
                    "Set Dot 2"
                }
            }
            AnalysisMode.SET_AIM_POINT -> "POA ${activeGroup?.name ?: ""}"
            AnalysisMode.MARK_IMPACTS -> "Shot Placement"
        }
    }

    val loupePath = Path().apply {
        addOval(Rect(loupeCenter, loupeRadius))
    }

    drawContext.canvas.save()
    drawContext.canvas.clipPath(loupePath)

    drawCircle(color = LENS_BG_COLOR, radius = loupeRadius, center = loupeCenter)

    drawImage(
        image = bitmap,
        srcOffset = IntOffset(srcX, srcY),
        srcSize = IntSize(srcWidth, srcHeight),
        dstOffset = IntOffset((loupeCenter.x - loupeRadius).toInt(), (loupeCenter.y - loupeRadius).toInt()),
        dstSize = IntSize((loupeRadius * 2f).toInt(), (loupeRadius * 2f).toInt())
    )

    val shadowColor = Color.Black
    val lineLen = 36f
    val gapLen = 6f
    val strokeW = 2.0f

    // Fine overlay crosshairs inside loupe
    drawLine(color = shadowColor, start = Offset(loupeCenter.x - lineLen, loupeCenter.y + 1f), end = Offset(loupeCenter.x - gapLen, loupeCenter.y + 1f), strokeWidth = strokeW + 1.5f)
    drawLine(color = shadowColor, start = Offset(loupeCenter.x + gapLen, loupeCenter.y + 1f), end = Offset(loupeCenter.x + lineLen, loupeCenter.y + 1f), strokeWidth = strokeW + 1.5f)
    drawLine(color = shadowColor, start = Offset(loupeCenter.x + 1f, loupeCenter.y - lineLen), end = Offset(loupeCenter.x + 1f, loupeCenter.y - gapLen), strokeWidth = strokeW + 1.5f)
    drawLine(color = shadowColor, start = Offset(loupeCenter.x + 1f, loupeCenter.y + gapLen), end = Offset(loupeCenter.x + 1f, loupeCenter.y + lineLen), strokeWidth = strokeW + 1.5f)

    drawLine(color = reticleColor, start = Offset(loupeCenter.x - lineLen, loupeCenter.y), end = Offset(loupeCenter.x - gapLen, loupeCenter.y), strokeWidth = strokeW)
    drawLine(color = reticleColor, start = Offset(loupeCenter.x + gapLen, loupeCenter.y), end = Offset(loupeCenter.x + lineLen, loupeCenter.y), strokeWidth = strokeW)
    drawLine(color = reticleColor, start = Offset(loupeCenter.x, loupeCenter.y - lineLen), end = Offset(loupeCenter.x, loupeCenter.y - gapLen), strokeWidth = strokeW)
    drawLine(color = reticleColor, start = Offset(loupeCenter.x, loupeCenter.y + gapLen), end = Offset(loupeCenter.x, loupeCenter.y + lineLen), strokeWidth = strokeW)

    // Render custom dot style shape inside loupe lens
    if (!isScannerMode) {
        when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> {
                val loupeDir = if (p1Canvas != null && p2Canvas != null) {
                    val dx = p2Canvas.x - p1Canvas.x
                    val dy = p2Canvas.y - p1Canvas.y
                    val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val unitDir = Offset(dx / len, dy / len)
                    if (isP2Touch) Offset(-unitDir.x, -unitDir.y) else unitDir
                } else {
                    Offset(1f, 0f)
                }
                drawCalibrationDotPoint(
                    pos = loupeCenter,
                    style = calibrationDotStyle,
                    color = reticleColor,
                    shadowColor = shadowColor,
                    direction = loupeDir
                )
            }
            AnalysisMode.SET_AIM_POINT -> drawAimDotPoint(pos = loupeCenter, style = aimDotStyle, color = reticleColor, shadowColor = shadowColor, isActiveGroup = true)
            AnalysisMode.MARK_IMPACTS -> drawShotDotPoint(pos = loupeCenter, style = shotDotStyle, groupColor = reticleColor, shadowColor = shadowColor, bulletRadiusPixels = 18f, isActiveGroup = true, index = 0, groupName = activeGroup?.name ?: "", textMeasurer = textMeasurer, showImpactNumbers = showImpactNumbers)
        }
    }

    drawCircle(color = shadowColor, radius = 4.5f, center = loupeCenter)
    drawCircle(color = reticleColor, radius = 2.5f, center = loupeCenter)

    drawContext.canvas.restore()

    drawCircle(color = Color(0x66000000), radius = loupeRadius + 3f, center = loupeCenter, style = Stroke(width = 6f))
    drawCircle(color = Color(0xFF1E212B), radius = loupeRadius, center = loupeCenter, style = Stroke(width = 4f))
    drawCircle(color = reticleColor, radius = loupeRadius - 1f, center = loupeCenter, style = Stroke(width = 2.5f))

    if (showImpactNumbers) {
        val titleLayout = textMeasurer.measure(
            text = contextTitle,
            style = TITLE_TEXT_STYLE
        )
        val pillW = titleLayout.size.width + 20f
        val pillH = titleLayout.size.height + 8f
        val pillTopLeft = Offset(loupeCenter.x - pillW / 2f, loupeCenter.y - loupeRadius + 14f)
        val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)

        drawRoundRect(color = Color(0xEE12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(10f, 10f))
        drawRoundRect(color = reticleColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(10f, 10f), style = Stroke(width = 1.5f))
        drawText(textLayoutResult = titleLayout, topLeft = Offset(pillRect.left + 10f, pillRect.top + 4f))
    }
}

