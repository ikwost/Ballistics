package com.eli.testai.ui.target.components.canvas

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MoaDotStyle
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.domain.util.TargetImageCoordinateUtil
import com.eli.testai.ui.target.AnalysisMode
import java.util.Locale
import kotlin.math.hypot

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

fun DrawScope.drawPhysicalTargetGrid(
    targetBitmap: ImageBitmap?,
    calibration: TargetCalibration,
    showTargetGrid: Boolean,
    gridTertiaryColor: Color
) {
    if (!showTargetGrid) return
    val canvasWidth = size.width
    val canvasHeight = size.height
    val bitmapW = targetBitmap?.width?.toFloat() ?: canvasWidth
    val bitmapH = targetBitmap?.height?.toFloat() ?: canvasHeight

    val p1Dot = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP1, bitmapW, bitmapH, canvasWidth, canvasHeight)
    val p2Dot = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP2, bitmapW, bitmapH, canvasWidth, canvasHeight)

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

    val shadowColor = Color(0x44000000)
    val minorGridColor = gridTertiaryColor.copy(alpha = 0.47f)
    val majorGridColor = gridTertiaryColor.copy(alpha = 0.80f)

    var stepX = 0
    var x = startX
    while (x <= canvasWidth) {
        val isMajor = stepX % 5 == 0
        val strokeW = if (isMajor) 1.8f else 1.0f
        val lineColor = if (isMajor) majorGridColor else minorGridColor

        val startShadow = Offset(x + 1f, 0f)
        val endShadow = Offset(x + 1f, canvasHeight)
        val startLine = Offset(x, 0f)
        val endLine = Offset(x, canvasHeight)

        drawLine(color = shadowColor, start = startShadow, end = endShadow, strokeWidth = strokeW)
        drawLine(color = lineColor, start = startLine, end = endLine, strokeWidth = strokeW)

        x += gridSpacing
        stepX++
    }

    var stepY = 0
    var y = startY
    while (y <= canvasHeight) {
        val isMajor = stepY % 5 == 0
        val strokeW = if (isMajor) 1.8f else 1.0f
        val lineColor = if (isMajor) majorGridColor else minorGridColor

        val startShadow = Offset(0f, y + 1f)
        val endShadow = Offset(canvasWidth, y + 1f)
        val startLine = Offset(0f, y)
        val endLine = Offset(canvasWidth, y)

        drawLine(color = shadowColor, start = startShadow, end = endShadow, strokeWidth = strokeW)
        drawLine(color = lineColor, start = startLine, end = endLine, strokeWidth = strokeW)

        y += gridSpacing
        stepY++
    }
}

fun DrawScope.drawCalibrationOverlay(
    mode: AnalysisMode,
    targetBitmap: ImageBitmap?,
    calibration: TargetCalibration,
    calibrationAccentColor: Color,
    textMeasurer: TextMeasurer,
    calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.PRECISION_RETICLE,
    showImpactNumbers: Boolean = true
) {
    if (mode != AnalysisMode.CALIBRATE_SCALE) return

    val canvasWidth = size.width
    val canvasHeight = size.height
    val bitmapW = targetBitmap?.width?.toFloat() ?: canvasWidth
    val bitmapH = targetBitmap?.height?.toFloat() ?: canvasHeight

    val p1 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP1, bitmapW, bitmapH, canvasWidth, canvasHeight)
    val p2 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP2, bitmapW, bitmapH, canvasWidth, canvasHeight)

    val (lineNormal, lineTangent) = if (p1 != null && p2 != null) {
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

    val shadowColor = Color(0xBB000000)

    p1?.let { pos ->
        drawCalibrationDotPoint(pos = pos, style = calibrationDotStyle, color = calibrationAccentColor, shadowColor = shadowColor)

        if (showImpactNumbers) {
            val textLayout = textMeasurer.measure(
                text = "Dot 1",
                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            val pillW = textLayout.size.width + 16f
            val pillH = textLayout.size.height + 6f
            val pillCenter = if (p2 != null) {
                pos - lineTangent * 56f + lineNormal * 76f
            } else {
                Offset(pos.x + 64f, pos.y - 68f)
            }
            val pillRect = Rect(pillCenter.x - pillW / 2f, pillCenter.y - pillH / 2f, pillCenter.x + pillW / 2f, pillCenter.y + pillH / 2f)
            drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = calibrationAccentColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
            drawText(textLayoutResult = textLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
        }
    }

    p2?.let { pos ->
        drawCalibrationDotPoint(pos = pos, style = calibrationDotStyle, color = calibrationAccentColor, shadowColor = shadowColor)

        if (showImpactNumbers) {
            val textLayout = textMeasurer.measure(
                text = "Dot 2",
                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            val pillW = textLayout.size.width + 16f
            val pillH = textLayout.size.height + 6f
            val pillCenter = if (p1 != null) {
                pos + lineTangent * 56f + lineNormal * 76f
            } else {
                Offset(pos.x + 64f, pos.y - 68f)
            }
            val pillRect = Rect(pillCenter.x - pillW / 2f, pillCenter.y - pillH / 2f, pillCenter.x + pillW / 2f, pillCenter.y + pillH / 2f)
            drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = calibrationAccentColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
            drawText(textLayoutResult = textLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
        }
    }

    if (p1 != null && p2 != null) {
        drawLine(color = shadowColor, start = p1, end = p2, strokeWidth = 5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f))
        drawLine(color = calibrationAccentColor, start = p1, end = p2, strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f))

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

            drawRoundRect(color = Color(0xEE12131A), topLeft = rectMid.topLeft, size = rectMid.size, cornerRadius = CornerRadius(10f, 10f))
            drawRoundRect(color = calibrationAccentColor, topLeft = rectMid.topLeft, size = rectMid.size, cornerRadius = CornerRadius(10f, 10f), style = Stroke(width = 2.0f))
            drawText(
                textLayoutResult = textLayout,
                topLeft = Offset(rectMid.left + 12f, rectMid.top + 6f)
            )
        }
    }
}

private fun DrawScope.drawCalibrationDotPoint(
    pos: Offset,
    style: CalibrationDotStyle,
    color: Color,
    shadowColor: Color
) {
    when (style) {
        CalibrationDotStyle.PRECISION_RETICLE -> {
            drawCircle(color = shadowColor, radius = 42f, center = pos, style = Stroke(width = 6f))
            drawCircle(color = shadowColor, radius = 18f, center = pos, style = Stroke(width = 4f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - 66f, pos.y), end = Offset(pos.x - 12f, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x + 12f, pos.y), end = Offset(pos.x + 66f, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - 66f), end = Offset(pos.x, pos.y - 12f), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + 12f), end = Offset(pos.x, pos.y + 66f), strokeWidth = 4.5f)

            drawCircle(color = color, radius = 42f, center = pos, style = Stroke(width = 3.5f))
            drawCircle(color = color.copy(alpha = 0.6f), radius = 18f, center = pos, style = Stroke(width = 2f))
            drawCircle(color = color, radius = 6f, center = pos)
            drawLine(color = color, start = Offset(pos.x - 66f, pos.y), end = Offset(pos.x - 12f, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x + 12f, pos.y), end = Offset(pos.x + 66f, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - 66f), end = Offset(pos.x, pos.y - 12f), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y + 12f), end = Offset(pos.x, pos.y + 66f), strokeWidth = 2.5f)
        }
        CalibrationDotStyle.MINIMALIST_PIN -> {
            drawCircle(color = shadowColor, radius = 36f, center = pos, style = Stroke(width = 5.5f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)

            drawCircle(color = color, radius = 36f, center = pos, style = Stroke(width = 3.5f))
            drawCircle(color = color, radius = 5f, center = pos)
        }
        CalibrationDotStyle.CORNER_BRACKETS -> {
            val b = 38f
            val arm = 18f
            val bPath = Path().apply {
                moveTo(pos.x - b, pos.y - b + arm)
                lineTo(pos.x - b, pos.y - b)
                lineTo(pos.x - b + arm, pos.y - b)

                moveTo(pos.x + b - arm, pos.y - b)
                lineTo(pos.x + b, pos.y - b)
                lineTo(pos.x + b, pos.y - b + arm)

                moveTo(pos.x + b, pos.y + b - arm)
                lineTo(pos.x + b, pos.y + b)
                lineTo(pos.x + b - arm, pos.y + b)

                moveTo(pos.x - b + arm, pos.y + b)
                lineTo(pos.x - b, pos.y + b)
                lineTo(pos.x - b, pos.y + b - arm)
            }
            drawPath(path = bPath, color = shadowColor, style = Stroke(width = 5.5f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)

            drawPath(path = bPath, color = color, style = Stroke(width = 3.5f))
            drawCircle(color = color, radius = 5f, center = pos)
        }
        CalibrationDotStyle.DIAMOND_CROSSHAIR -> {
            val r = 40f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = 5.5f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - 24f, pos.y), end = Offset(pos.x + 24f, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - 24f), end = Offset(pos.x, pos.y + 24f), strokeWidth = 4.5f)

            drawPath(path = dPath, color = color, style = Stroke(width = 3.5f))
            drawCircle(color = color, radius = 5f, center = pos)
            drawLine(color = color, start = Offset(pos.x - 24f, pos.y), end = Offset(pos.x + 24f, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - 24f), end = Offset(pos.x, pos.y + 24f), strokeWidth = 2.5f)
        }
        CalibrationDotStyle.BULLSEYE_RING -> {
            drawCircle(color = shadowColor, radius = 44f, center = pos, style = Stroke(width = 5.5f))
            drawCircle(color = shadowColor, radius = 22f, center = pos, style = Stroke(width = 4.5f))
            drawCircle(color = shadowColor, radius = 9f, center = pos)

            drawCircle(color = color, radius = 44f, center = pos, style = Stroke(width = 3.5f))
            drawCircle(color = color, radius = 22f, center = pos, style = Stroke(width = 2.5f))
            drawCircle(color = color, radius = 6f, center = pos)
        }
        CalibrationDotStyle.OCTAGON_GRID -> {
            val r = 40f
            val a = r * 0.414f
            val octPath = Path().apply {
                moveTo(pos.x - a, pos.y - r)
                lineTo(pos.x + a, pos.y - r)
                lineTo(pos.x + r, pos.y - a)
                lineTo(pos.x + r, pos.y + a)
                lineTo(pos.x + a, pos.y + r)
                lineTo(pos.x - a, pos.y + r)
                lineTo(pos.x - r, pos.y + a)
                lineTo(pos.x - r, pos.y - a)
                close()
            }
            drawPath(path = octPath, color = shadowColor, style = Stroke(width = 5.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 4.5f)

            drawPath(path = octPath, color = color, style = Stroke(width = 3.5f))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 2.5f)
            drawCircle(color = color, radius = 5f, center = pos)
        }
        CalibrationDotStyle.CROSS_HAIR_BOX -> {
            val b = 32f
            val ext = 52f
            val boxRect = Rect(pos.x - b, pos.y - b, pos.x + b, pos.y + b)
            drawRoundRect(color = shadowColor, topLeft = boxRect.topLeft, size = boxRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 5.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = 4.5f)

            drawRoundRect(color = color, topLeft = boxRect.topLeft, size = boxRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 3.5f))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 2.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = 2.5f)
            drawCircle(color = color, radius = 5f, center = pos)
        }
    }
}

fun DrawScope.drawShotGroupsOverlay(
    targetBitmap: ImageBitmap?,
    isScannerMode: Boolean,
    groups: List<ShotGroup>,
    activeGroupIndex: Int,
    calibration: TargetCalibration,
    secondaryAccentColor: Color,
    textMeasurer: TextMeasurer,
    aimDotStyle: AimDotStyle = AimDotStyle.SCOPE_DIAMOND,
    shotDotStyle: ShotDotStyle = ShotDotStyle.RING_WITH_DOT,
    aimDotColorOverride: Color? = null,
    shotDotColorOverride: Color? = null,
    moaDotStyle: MoaDotStyle = MoaDotStyle.MPI_CROSSHAIR_RING,
    moaDotColorOverride: Color? = null,
    showImpactNumbers: Boolean = true
) {
    if (targetBitmap == null || isScannerMode) return

    val canvasWidth = size.width
    val canvasHeight = size.height
    val bitmapW = targetBitmap.width.toFloat()
    val bitmapH = targetBitmap.height.toFloat()

    val p1 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP1, bitmapW, bitmapH, canvasWidth, canvasHeight)
    val p2 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP2, bitmapW, bitmapH, canvasWidth, canvasHeight)
    val pixelsPerInch = if (p1 != null && p2 != null && calibration.referenceLengthInches > 0f) {
        hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()).toFloat() / calibration.referenceLengthInches
    } else {
        100f
    }

    val bulletRadiusPixels = (calibration.caliber.diameterInches * pixelsPerInch / 2f).coerceAtLeast(14f)
    val shadowColor = Color(0xBB000000)

    groups.forEachIndexed { groupIdx, group ->
        val groupColor = Color(group.colorHex)
        val aimColor = aimDotColorOverride ?: groupColor
        val shotColor = shotDotColorOverride ?: groupColor
        val isActiveGroup = groupIdx == activeGroupIndex

        val screenAimPoint = TargetImageCoordinateUtil.normalizedToCanvasOrNull(group.aimPoint, bitmapW, bitmapH, canvasWidth, canvasHeight)

        screenAimPoint?.let { poa ->
            drawAimDotPoint(pos = poa, style = aimDotStyle, color = aimColor, shadowColor = shadowColor, isActiveGroup = isActiveGroup)

            if (showImpactNumbers) {
                val poaTextLayout = textMeasurer.measure(
                    text = "POA ${group.name}",
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                val pillW = poaTextLayout.size.width + 16f
                val pillH = poaTextLayout.size.height + 6f
                val pillTopLeft = Offset(poa.x + 56f, poa.y - 24f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
                drawRoundRect(color = aimColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
                drawText(textLayoutResult = poaTextLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
            }
        }

        val screenImpacts: List<Offset> = group.impacts.map { imp ->
            TargetImageCoordinateUtil.normalizedToCanvas(imp.offset, bitmapW, bitmapH, canvasWidth, canvasHeight)
        }

        group.result?.let { groupRes ->
            if (screenImpacts.size >= 2) {
                val shotA = screenImpacts.getOrNull(groupRes.furthestShotIndexA)
                val shotB = screenImpacts.getOrNull(groupRes.furthestShotIndexB)

                if (shotA != null && shotB != null) {
                    drawLine(
                        color = shotColor,
                        start = shotA,
                        end = shotB,
                        strokeWidth = if (isActiveGroup) 3f else 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )

                    val dx = shotB.x - shotA.x
                    val dy = shotB.y - shotA.y
                    val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    var nx = -dy / len
                    var ny = dx / len
                    if (ny > 0f) { nx = -nx; ny = -ny }
                    val offsetDist = 28f
                    val esMid = Offset((shotA.x + shotB.x) / 2f + nx * offsetDist, (shotA.y + shotB.y) / 2f + ny * offsetDist)

                    val spreadText = String.format(Locale.US, "[%s] ES: %.2f MOA", group.name, groupRes.extremeSpreadMOA)
                    val spreadLayout = textMeasurer.measure(
                        text = spreadText,
                        style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )

                    val pillW = spreadLayout.size.width + 16f
                    val pillH = spreadLayout.size.height + 6f
                    val pillRect = Rect(esMid.x - pillW / 2f, esMid.y - pillH / 2f, esMid.x + pillW / 2f, esMid.y + pillH / 2f)

                    drawRoundRect(color = Color(0xEE12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
                    drawRoundRect(color = shotColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
                    drawText(textLayoutResult = spreadLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
                }
            }
        }

        screenImpacts.forEachIndexed { index, impactPos ->
            drawShotDotPoint(
                pos = impactPos,
                style = shotDotStyle,
                groupColor = shotColor,
                shadowColor = shadowColor,
                bulletRadiusPixels = bulletRadiusPixels,
                isActiveGroup = isActiveGroup,
                index = index,
                groupName = group.name,
                textMeasurer = textMeasurer,
                showImpactNumbers = showImpactNumbers
            )
        }

        if (group.result != null && screenImpacts.isNotEmpty()) {
            val mpiX = screenImpacts.map { it.x.toDouble() }.average().toFloat()
            val mpiY = screenImpacts.map { it.y.toDouble() }.average().toFloat()
            val mpiOffset = Offset(mpiX, mpiY)
            val mpiColor = moaDotColorOverride ?: secondaryAccentColor

            screenAimPoint?.let { poa ->
                drawLine(
                    color = mpiColor,
                    start = poa,
                    end = mpiOffset,
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            drawMoaDotPoint(pos = mpiOffset, style = moaDotStyle, color = mpiColor, shadowColor = shadowColor)
        }
    }
}

private fun DrawScope.drawMoaDotPoint(
    pos: Offset,
    style: MoaDotStyle,
    color: Color,
    shadowColor: Color
) {
    when (style) {
        MoaDotStyle.MPI_CROSSHAIR_RING -> {
            val r = 24f
            val ext = 36f
            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = 4.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = 3.5f)

            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = 2.5f))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y + ext), strokeWidth = 1.8f)
            drawCircle(color = color, radius = 4f, center = pos)
        }
        MoaDotStyle.TARGET_BULLSEYE -> {
            val r1 = 26f
            val r2 = 12f
            drawCircle(color = shadowColor, radius = r1, center = pos, style = Stroke(width = 4.5f))
            drawCircle(color = shadowColor, radius = r2, center = pos)

            drawCircle(color = color, radius = r1, center = pos, style = Stroke(width = 2.5f))
            drawCircle(color = color, radius = r2, center = pos)
            drawCircle(color = Color.White, radius = 3f, center = pos)
        }
        MoaDotStyle.CONCENTRIC_CIRCLES -> {
            val r1 = 28f
            val r2 = 16f
            val r3 = 6f
            drawCircle(color = shadowColor, radius = r1, center = pos, style = Stroke(width = 4.5f))
            drawCircle(color = shadowColor, radius = r2, center = pos, style = Stroke(width = 3.5f))
            drawCircle(color = shadowColor, radius = r3, center = pos)

            drawCircle(color = color, radius = r1, center = pos, style = Stroke(width = 2.5f))
            drawCircle(color = color, radius = r2, center = pos, style = Stroke(width = 1.8f))
            drawCircle(color = color, radius = r3, center = pos)
        }
        MoaDotStyle.TACTICAL_DIAMOND -> {
            val r = 26f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = 4.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 3.5f)

            drawPath(path = dPath, color = color, style = Stroke(width = 2.5f))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 1.8f)
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
        MoaDotStyle.STAR_RETICLE -> {
            val r = 28f
            val rInner = 10f
            drawCircle(color = shadowColor, radius = rInner, center = pos, style = Stroke(width = 3.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x - r * 0.707f, pos.y - r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y + r * 0.707f), strokeWidth = 3f)
            drawLine(color = shadowColor, start = Offset(pos.x - r * 0.707f, pos.y + r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y - r * 0.707f), strokeWidth = 3f)

            drawCircle(color = color, radius = rInner, center = pos, style = Stroke(width = 2f))
            drawLine(color = color, start = Offset(pos.x - r, pos.y), end = Offset(pos.x + r, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y - r), end = Offset(pos.x, pos.y + r), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x - r * 0.707f, pos.y - r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y + r * 0.707f), strokeWidth = 1.5f)
            drawLine(color = color, start = Offset(pos.x - r * 0.707f, pos.y + r * 0.707f), end = Offset(pos.x + r * 0.707f, pos.y - r * 0.707f), strokeWidth = 1.5f)
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
        MoaDotStyle.QUAD_TICK_CIRCLE -> {
            val r = 24f
            val ext = 36f
            val gap = 14f
            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = 4.5f))
            drawLine(color = shadowColor, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y - gap), strokeWidth = 3.5f)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + ext), strokeWidth = 3.5f)

            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = 2.5f))
            drawLine(color = color, start = Offset(pos.x - ext, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + ext, pos.y), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y - ext), end = Offset(pos.x, pos.y - gap), strokeWidth = 1.8f)
            drawLine(color = color, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + ext), strokeWidth = 1.8f)
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
        MoaDotStyle.DELTA_CENTER -> {
            val h = 28f
            val halfW = 22f
            val deltaPath = Path().apply {
                moveTo(pos.x, pos.y + h * 0.6f)
                lineTo(pos.x + halfW, pos.y - h * 0.5f)
                lineTo(pos.x - halfW, pos.y - h * 0.5f)
                close()
            }
            drawPath(path = deltaPath, color = shadowColor, style = Stroke(width = 4.5f))
            drawCircle(color = shadowColor, radius = 4f, center = pos)

            drawPath(path = deltaPath, color = color, style = Stroke(width = 2.5f))
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
    }
}

private fun DrawScope.drawAimDotPoint(
    pos: Offset,
    style: AimDotStyle,
    color: Color,
    shadowColor: Color,
    isActiveGroup: Boolean
) {
    val swActive = if (isActiveGroup) 2f else 1f
    when (style) {
        AimDotStyle.SCOPE_DIAMOND -> {
            val r = 48f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = 4f + swActive * 2f))
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)
            drawLine(color = shadowColor, start = Offset(pos.x - 72f, pos.y), end = Offset(pos.x - 18f, pos.y), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x + 18f, pos.y), end = Offset(pos.x + 72f, pos.y), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - 72f), end = Offset(pos.x, pos.y - 18f), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + 18f), end = Offset(pos.x, pos.y + 72f), strokeWidth = 4.5f + swActive)

            drawPath(path = dPath, color = color, style = Stroke(width = 2f + swActive))
            drawCircle(color = color, radius = 6f, center = pos)
            drawLine(color = color, start = Offset(pos.x - 72f, pos.y), end = Offset(pos.x - 18f, pos.y), strokeWidth = 2.5f + swActive * 0.5f)
            drawLine(color = color, start = Offset(pos.x + 18f, pos.y), end = Offset(pos.x + 72f, pos.y), strokeWidth = 2.5f + swActive * 0.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y - 72f), end = Offset(pos.x, pos.y - 18f), strokeWidth = 2.5f + swActive * 0.5f)
            drawLine(color = color, start = Offset(pos.x, pos.y + 18f), end = Offset(pos.x, pos.y + 72f), strokeWidth = 2.5f + swActive * 0.5f)
        }
        AimDotStyle.MIL_DOT_CROSSHAIR -> {
            val gap = 16f
            val outer = 64f
            drawLine(color = shadowColor, start = Offset(pos.x - outer, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = 6f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + outer, pos.y), strokeWidth = 6f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - outer), end = Offset(pos.x, pos.y - gap), strokeWidth = 6f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + outer), strokeWidth = 6f + swActive)
            drawCircle(color = shadowColor, radius = 7.5f, center = pos)

            drawLine(color = color, start = Offset(pos.x - outer, pos.y), end = Offset(pos.x - gap, pos.y), strokeWidth = 3.5f + swActive)
            drawLine(color = color, start = Offset(pos.x + gap, pos.y), end = Offset(pos.x + outer, pos.y), strokeWidth = 3.5f + swActive)
            drawLine(color = color, start = Offset(pos.x, pos.y - outer), end = Offset(pos.x, pos.y - gap), strokeWidth = 3.5f + swActive)
            drawLine(color = color, start = Offset(pos.x, pos.y + gap), end = Offset(pos.x, pos.y + outer), strokeWidth = 3.5f + swActive)
            drawCircle(color = color, radius = 4f, center = pos)
        }
        AimDotStyle.TACTICAL_CHEVRON -> {
            val h = 48f
            val halfW = 36f
            val chevPath = Path().apply {
                moveTo(pos.x, pos.y - h * 0.7f)
                lineTo(pos.x + halfW, pos.y + h * 0.7f)
                lineTo(pos.x + halfW * 0.5f, pos.y + h * 0.7f)
                lineTo(pos.x, pos.y - h * 0.2f)
                lineTo(pos.x - halfW * 0.5f, pos.y + h * 0.7f)
                lineTo(pos.x - halfW, pos.y + h * 0.7f)
                close()
            }
            drawPath(path = chevPath, color = shadowColor)
            drawCircle(color = shadowColor, radius = 6f, center = Offset(pos.x, pos.y - h * 0.7f))

            drawPath(path = chevPath, color = color)
            drawCircle(color = Color.White, radius = 3.5f, center = Offset(pos.x, pos.y - h * 0.7f))
        }
        AimDotStyle.OPEN_CIRCLE -> {
            val r = 44f
            drawCircle(color = shadowColor, radius = r, center = pos, style = Stroke(width = 6f + swActive))
            drawCircle(color = color, radius = r, center = pos, style = Stroke(width = 3.5f + swActive))
        }
        AimDotStyle.REFLEX_DOT -> {
            val rOuter = 46f
            drawCircle(color = shadowColor, radius = rOuter, center = pos, style = Stroke(width = 5f))
            drawCircle(color = color.copy(alpha = 0.3f), radius = rOuter, center = pos)
            drawCircle(color = color, radius = rOuter, center = pos, style = Stroke(width = 3f))

            drawCircle(color = shadowColor, radius = 9f, center = pos)
            drawCircle(color = Color(0xFFFF1744), radius = 6.5f, center = pos)
            drawCircle(color = Color.White, radius = 2.5f, center = pos)
        }
        AimDotStyle.HOLO_RING_CROSS -> {
            val rOuter = 48f
            val tickExt = 66f
            drawCircle(color = shadowColor, radius = rOuter, center = pos, style = Stroke(width = 5f + swActive))
            drawLine(color = shadowColor, start = Offset(pos.x - tickExt, pos.y), end = Offset(pos.x - rOuter, pos.y), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x + rOuter, pos.y), end = Offset(pos.x + tickExt, pos.y), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - tickExt), end = Offset(pos.x, pos.y - rOuter), strokeWidth = 4.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y + rOuter), end = Offset(pos.x, pos.y + tickExt), strokeWidth = 4.5f + swActive)
            drawCircle(color = shadowColor, radius = 6f, center = pos)

            drawCircle(color = color, radius = rOuter, center = pos, style = Stroke(width = 3f + swActive))
            drawLine(color = color, start = Offset(pos.x - tickExt, pos.y), end = Offset(pos.x - rOuter, pos.y), strokeWidth = 2.5f + swActive)
            drawLine(color = color, start = Offset(pos.x + rOuter, pos.y), end = Offset(pos.x + tickExt, pos.y), strokeWidth = 2.5f + swActive)
            drawLine(color = color, start = Offset(pos.x, pos.y - tickExt), end = Offset(pos.x, pos.y - rOuter), strokeWidth = 2.5f + swActive)
            drawLine(color = color, start = Offset(pos.x, pos.y + rOuter), end = Offset(pos.x, pos.y + tickExt), strokeWidth = 2.5f + swActive)
            drawCircle(color = color, radius = 3.5f, center = pos)
        }
        AimDotStyle.DUAL_CHEVRON -> {
            val h = 36f
            val halfW = 30f
            val pathTop = Path().apply {
                moveTo(pos.x, pos.y - h * 1.3f)
                lineTo(pos.x + halfW, pos.y - h * 0.2f)
                lineTo(pos.x - halfW, pos.y - h * 0.2f)
                close()
            }
            val pathBot = Path().apply {
                moveTo(pos.x, pos.y + h * 0.1f)
                lineTo(pos.x + halfW, pos.y + h * 1.2f)
                lineTo(pos.x - halfW, pos.y + h * 1.2f)
                close()
            }
            drawPath(path = pathTop, color = shadowColor, style = Stroke(width = 5f + swActive))
            drawPath(path = pathBot, color = shadowColor, style = Stroke(width = 5f + swActive))

            drawPath(path = pathTop, color = color, style = Stroke(width = 3f + swActive))
            drawPath(path = pathBot, color = color, style = Stroke(width = 3f + swActive))
            drawCircle(color = color, radius = 4f, center = Offset(pos.x, pos.y - h * 1.3f))
        }
    }
}

private fun DrawScope.drawShotDotPoint(
    pos: Offset,
    style: ShotDotStyle,
    groupColor: Color,
    shadowColor: Color,
    bulletRadiusPixels: Float,
    isActiveGroup: Boolean,
    index: Int,
    groupName: String,
    textMeasurer: TextMeasurer,
    showImpactNumbers: Boolean = true
) {
    val swActive = if (isActiveGroup) 2f else 1f

    when (style) {
        ShotDotStyle.RING_WITH_DOT -> {
            drawCircle(color = shadowColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 3.5f + swActive))
            drawCircle(color = groupColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 2.0f + swActive))
            drawCircle(color = Color.Yellow, radius = 5f, center = pos)
            drawCircle(color = shadowColor, radius = 2f, center = pos)

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(
                    text = numberText,
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
        ShotDotStyle.TACTICAL_CROSSHAIR -> {
            val arm = bulletRadiusPixels * 1.4f
            drawCircle(color = shadowColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 3.5f + swActive))
            drawLine(color = shadowColor, start = Offset(pos.x - arm, pos.y), end = Offset(pos.x + arm, pos.y), strokeWidth = 3.5f + swActive)
            drawLine(color = shadowColor, start = Offset(pos.x, pos.y - arm), end = Offset(pos.x, pos.y + arm), strokeWidth = 3.5f + swActive)

            drawCircle(color = groupColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 2.0f + swActive))
            drawLine(color = groupColor, start = Offset(pos.x - arm, pos.y), end = Offset(pos.x + arm, pos.y), strokeWidth = 2.0f + swActive)
            drawLine(color = groupColor, start = Offset(pos.x, pos.y - arm), end = Offset(pos.x, pos.y + arm), strokeWidth = 2.0f + swActive)
            drawCircle(color = Color.White, radius = 3f, center = pos)

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(
                    text = numberText,
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
        ShotDotStyle.SOLID_BULLET_HOLE -> {
            drawCircle(color = shadowColor, radius = bulletRadiusPixels + 2f, center = pos)
            drawCircle(color = Color(0xFF1B1E28), radius = bulletRadiusPixels, center = pos)
            drawCircle(color = groupColor, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 2.0f + swActive))

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(
                    text = numberText,
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
        ShotDotStyle.TRIANGLE_POINTER -> {
            val h = bulletRadiusPixels * 1.5f
            val halfW = bulletRadiusPixels * 1.2f
            val triPath = Path().apply {
                moveTo(pos.x, pos.y - h * 0.6f)
                lineTo(pos.x + halfW, pos.y + h * 0.6f)
                lineTo(pos.x - halfW, pos.y + h * 0.6f)
                close()
            }
            drawPath(path = triPath, color = shadowColor, style = Stroke(width = 4f + swActive))
            drawCircle(color = shadowColor, radius = 5f, center = pos)

            drawPath(path = triPath, color = groupColor, style = Stroke(width = 2.5f + swActive))
            drawCircle(color = Color.Yellow, radius = 3f, center = pos)

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(
                    text = numberText,
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
        ShotDotStyle.NUMBERED_BADGE -> {
            val bw = (32f).coerceAtLeast(32f)
            val bh = (32f).coerceAtLeast(32f)
            val badgeRect = Rect(pos.x - bw / 2f, pos.y - bh / 2f, pos.x + bw / 2f, pos.y + bh / 2f)

            drawRoundRect(color = shadowColor, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = Color(0xEE12131A), topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = groupColor, topLeft = badgeRect.topLeft, size = badgeRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 2.0f + swActive))

            if (showImpactNumbers) {
                val numberText = "${index + 1}"
                val labelLayout = textMeasurer.measure(
                    text = numberText,
                    style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
                val textX = pos.x - labelLayout.size.width / 2f
                val textY = pos.y - labelLayout.size.height / 2f
                drawText(textLayoutResult = labelLayout, topLeft = Offset(textX, textY))
            }
        }
        ShotDotStyle.DIAMOND_BADGE -> {
            val r = bulletRadiusPixels * 1.4f
            val dPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + r, pos.y)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - r, pos.y)
                close()
            }
            drawPath(path = dPath, color = shadowColor)
            drawPath(path = dPath, color = Color(0xEE12131A))
            drawPath(path = dPath, color = groupColor, style = Stroke(width = 2.0f + swActive))

            if (showImpactNumbers) {
                val numberText = "${index + 1}"
                val labelLayout = textMeasurer.measure(
                    text = numberText,
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                val textX = pos.x - labelLayout.size.width / 2f
                val textY = pos.y - labelLayout.size.height / 2f
                drawText(textLayoutResult = labelLayout, topLeft = Offset(textX, textY))
            }
        }
        ShotDotStyle.HEXAGON_MARKER -> {
            val r = bulletRadiusPixels * 1.3f
            val dx = r * 0.866f
            val dy = r * 0.5f
            val hexPath = Path().apply {
                moveTo(pos.x, pos.y - r)
                lineTo(pos.x + dx, pos.y - dy)
                lineTo(pos.x + dx, pos.y + dy)
                lineTo(pos.x, pos.y + r)
                lineTo(pos.x - dx, pos.y + dy)
                lineTo(pos.x - dx, pos.y - dy)
                close()
            }
            drawPath(path = hexPath, color = shadowColor, style = Stroke(width = 4f + swActive))
            drawCircle(color = shadowColor, radius = 5f, center = pos)

            drawPath(path = hexPath, color = groupColor, style = Stroke(width = 2.5f + swActive))
            drawCircle(color = Color.Yellow, radius = 3f, center = pos)

            if (showImpactNumbers) {
                val numberText = "$groupName${index + 1}"
                val labelLayout = textMeasurer.measure(
                    text = numberText,
                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                val pillW = labelLayout.size.width + 12f
                val pillH = labelLayout.size.height + 4f
                val pillTopLeft = Offset(pos.x + bulletRadiusPixels + 4f, pos.y - bulletRadiusPixels - 12f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
                drawText(textLayoutResult = labelLayout, topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f))
            }
        }
    }
}

fun DrawScope.drawScannerQuadOverlay(
    isScannerMode: Boolean,
    scannerQuad: PerspectiveQuad?,
    isQuadValid: Boolean,
    gridTertiaryColor: Color,
    errorColor: Color
) {
    if (!isScannerMode || scannerQuad == null) return

    val canvasWidth = size.width
    val canvasHeight = size.height

    val pTL = scannerQuad.topLeft
    val pTR = scannerQuad.topRight
    val pBR = scannerQuad.bottomRight
    val pBL = scannerQuad.bottomLeft

    val quadColor = if (isQuadValid) gridTertiaryColor else errorColor

    val maskPath = Path().apply {
        fillType = PathFillType.EvenOdd
        moveTo(0f, 0f)
        lineTo(canvasWidth, 0f)
        lineTo(canvasWidth, canvasHeight)
        lineTo(0f, canvasHeight)
        close()
        moveTo(pTL.x, pTL.y)
        lineTo(pTR.x, pTR.y)
        lineTo(pBR.x, pBR.y)
        lineTo(pBL.x, pBL.y)
        close()
    }
    drawPath(path = maskPath, color = Color(0x99000000))

    val borderPath = Path().apply {
        moveTo(pTL.x, pTL.y)
        lineTo(pTR.x, pTR.y)
        lineTo(pBR.x, pBR.y)
        lineTo(pBL.x, pBL.y)
        close()
    }
    drawPath(path = borderPath, color = Color(0x66000000), style = Stroke(width = 4f))
    drawPath(path = borderPath, color = quadColor, style = Stroke(width = 2.5f))

    val corners = listOf(pTL, pTR, pBR, pBL)
    corners.forEach { pos ->
        drawCircle(color = Color.Black, radius = 24f, center = pos)
        drawCircle(color = quadColor, radius = 20f, center = pos)
        drawCircle(color = Color.Black, radius = 8f, center = pos)
        drawCircle(color = quadColor, radius = 4f, center = pos)
    }
}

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
    calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.PRECISION_RETICLE,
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
    val srcWidth = cropW.toInt().coerceAtLeast(1)
    val srcHeight = cropH.toInt().coerceAtLeast(1)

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

    val contextTitle = if (isScannerMode) {
        "Corner Align"
    } else {
        when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> {
                val p1 = calibration.referenceP1
                val p2 = calibration.referenceP2
                if (p1 != null && hypot((touchPos.x - p1.x).toDouble(), (touchPos.y - p1.y).toDouble()) < 96f) {
                    "Dot 1"
                } else if (p2 != null && hypot((touchPos.x - p2.x).toDouble(), (touchPos.y - p2.y).toDouble()) < 96f) {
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

    drawCircle(color = Color(0xFF10121A), radius = loupeRadius, center = loupeCenter)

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
            AnalysisMode.CALIBRATE_SCALE -> drawCalibrationDotPoint(pos = loupeCenter, style = calibrationDotStyle, color = reticleColor, shadowColor = shadowColor)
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
            style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
