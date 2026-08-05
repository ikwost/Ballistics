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
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.util.PerspectiveQuad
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
    targetImageUri: String?,
    calibration: TargetCalibration,
    showTargetGrid: Boolean,
    gridTertiaryColor: Color
) {
    if (!showTargetGrid) return
    val canvasWidth = size.width
    val canvasHeight = size.height

    val p1Dot = if (targetImageUri != null) calibration.referenceP1 else null
    val p2Dot = if (targetImageUri != null) calibration.referenceP2 else null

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

        drawLine(color = shadowColor, start = Offset(x + 1f, 0f), end = Offset(x + 1f, canvasHeight), strokeWidth = strokeW)
        drawLine(color = lineColor, start = Offset(x, 0f), end = Offset(x, canvasHeight), strokeWidth = strokeW)

        x += gridSpacing
        stepX++
    }

    var stepY = 0
    var y = startY
    while (y <= canvasHeight) {
        val isMajor = stepY % 5 == 0
        val strokeW = if (isMajor) 1.8f else 1.0f
        val lineColor = if (isMajor) majorGridColor else minorGridColor

        drawLine(color = shadowColor, start = Offset(0f, y + 1f), end = Offset(canvasWidth, y + 1f), strokeWidth = strokeW)
        drawLine(color = lineColor, start = Offset(0f, y), end = Offset(canvasWidth, y), strokeWidth = strokeW)

        y += gridSpacing
        stepY++
    }
}

fun DrawScope.drawCalibrationOverlay(
    mode: AnalysisMode,
    targetImageUri: String?,
    calibration: TargetCalibration,
    calibrationAccentColor: Color,
    textMeasurer: TextMeasurer
) {
    if (mode != AnalysisMode.CALIBRATE_SCALE) return

    val p1 = if (targetImageUri != null) calibration.referenceP1 else null
    val p2 = if (targetImageUri != null) calibration.referenceP2 else null

    p1?.let { pos ->
        drawCircle(color = calibrationAccentColor, radius = 18f, center = pos, style = Stroke(width = 3.5f))
        drawCircle(color = calibrationAccentColor, radius = 5f, center = pos)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x - 30f, pos.y), end = Offset(pos.x + 30f, pos.y), strokeWidth = 2.5f)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x, pos.y - 30f), end = Offset(pos.x, pos.y + 30f), strokeWidth = 2.5f)

        val textLayout = textMeasurer.measure(
            text = "Dot 1",
            style = TextStyle(color = calibrationAccentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        )
        drawText(textLayoutResult = textLayout, topLeft = Offset(pos.x + 22f, pos.y - 28f))
    }

    p2?.let { pos ->
        drawCircle(color = calibrationAccentColor, radius = 18f, center = pos, style = Stroke(width = 3.5f))
        drawCircle(color = calibrationAccentColor, radius = 5f, center = pos)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x - 30f, pos.y), end = Offset(pos.x + 30f, pos.y), strokeWidth = 2.5f)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x, pos.y - 30f), end = Offset(pos.x, pos.y + 30f), strokeWidth = 2.5f)

        val textLayout = textMeasurer.measure(
            text = "Dot 2",
            style = TextStyle(color = calibrationAccentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        )
        drawText(textLayoutResult = textLayout, topLeft = Offset(pos.x + 22f, pos.y - 28f))
    }

    if (p1 != null && p2 != null) {
        drawLine(color = calibrationAccentColor, start = p1, end = p2, strokeWidth = 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f))

        val unitStr = if (calibration.unit == MeasurementUnit.CENTIMETERS) "cm" else "in"
        val scaleText = String.format(Locale.US, "Scale: %.2f %s", calibration.referenceLength, unitStr)

        val scaleMid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
        val textLayout = textMeasurer.measure(
            text = scaleText,
            style = TextStyle(color = calibrationAccentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        )

        val bwMid = textLayout.size.width + 24f
        val bhMid = textLayout.size.height + 12f
        val rectMid = Rect(scaleMid.x - bwMid / 2f, scaleMid.y - bhMid / 2f, scaleMid.x + bwMid / 2f, scaleMid.y + bhMid / 2f)

        drawRoundRect(color = Color(0xEE000000), topLeft = rectMid.topLeft, size = rectMid.size, cornerRadius = CornerRadius(10f, 10f))
        drawRoundRect(color = calibrationAccentColor, topLeft = rectMid.topLeft, size = rectMid.size, cornerRadius = CornerRadius(10f, 10f), style = Stroke(width = 2.0f))
        drawText(
            textLayoutResult = textLayout,
            topLeft = Offset(rectMid.left + 12f, rectMid.top + 6f)
        )
    }
}

fun DrawScope.drawShotGroupsOverlay(
    targetBitmap: ImageBitmap?,
    isScannerMode: Boolean,
    groups: List<ShotGroup>,
    activeGroupIndex: Int,
    calibration: TargetCalibration,
    secondaryAccentColor: Color,
    textMeasurer: TextMeasurer
) {
    if (targetBitmap == null || isScannerMode) return

    val p1 = calibration.referenceP1
    val p2 = calibration.referenceP2
    val pixelsPerInch = if (p1 != null && p2 != null && calibration.referenceLengthInches > 0f) {
        hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()).toFloat() / calibration.referenceLengthInches
    } else {
        100f
    }

    val bulletRadiusPixels = (calibration.caliber.diameterInches * pixelsPerInch / 2f).coerceAtLeast(12f)

    groups.forEachIndexed { groupIdx, group ->
        val groupColor = Color(group.colorHex)
        val isActiveGroup = groupIdx == activeGroupIndex

        group.aimPoint?.let { poa ->
            drawCircle(color = groupColor, radius = 24f, center = poa, style = Stroke(width = if (isActiveGroup) 4f else 2f))
            drawCircle(color = groupColor, radius = 6f, center = poa)
            drawLine(color = groupColor, start = Offset(poa.x - 36f, poa.y), end = Offset(poa.x + 36f, poa.y), strokeWidth = 2f)
            drawLine(color = groupColor, start = Offset(poa.x, poa.y - 36f), end = Offset(poa.x, poa.y + 36f), strokeWidth = 2f)

            val poaTextLayout = textMeasurer.measure(
                text = "POA ${group.name}",
                style = TextStyle(color = groupColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            )
            drawText(textLayoutResult = poaTextLayout, topLeft = Offset(poa.x + 28f, poa.y - 12f))
        }

        group.result?.let { groupRes ->
            if (group.impacts.size >= 2) {
                val shotA = group.impacts.getOrNull(groupRes.furthestShotIndexA)?.offset
                val shotB = group.impacts.getOrNull(groupRes.furthestShotIndexB)?.offset

                if (shotA != null && shotB != null) {
                    drawLine(
                        color = groupColor,
                        start = shotA,
                        end = shotB,
                        strokeWidth = if (isActiveGroup) 3f else 1.5f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )

                    val midX = (shotA.x + shotB.x) / 2f
                    val midY = (shotA.y + shotB.y) / 2f - 20f
                    val spreadText = String.format(Locale.US, "[%s] ES: %.2f MOA", group.name, groupRes.extremeSpreadMOA)
                    val spreadLayout = textMeasurer.measure(
                        text = spreadText,
                        style = TextStyle(color = groupColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    drawText(textLayoutResult = spreadLayout, topLeft = Offset(midX - spreadLayout.size.width / 2f, midY))
                }
            }
        }

        group.impacts.forEachIndexed { index, impact ->
            drawCircle(
                color = groupColor,
                radius = bulletRadiusPixels,
                center = impact.offset,
                style = Stroke(width = if (isActiveGroup) 3f else 1.5f)
            )
            drawCircle(color = Color.Yellow, radius = 4f, center = impact.offset)

            val numberText = "${group.name}${index + 1}"
            val labelLayout = textMeasurer.measure(
                text = numberText,
                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(impact.offset.x + bulletRadiusPixels + 4f, impact.offset.y - bulletRadiusPixels - 4f)
            )
        }

        if (group.result != null && group.impacts.isNotEmpty()) {
            val mpiX = group.impacts.map { it.offset.x }.average().toFloat()
            val mpiY = group.impacts.map { it.offset.y }.average().toFloat()
            val mpiOffset = Offset(mpiX, mpiY)

            group.aimPoint?.let { poa ->
                drawLine(
                    color = secondaryAccentColor,
                    start = poa,
                    end = mpiOffset,
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            drawCircle(color = secondaryAccentColor, radius = 20f, center = mpiOffset, style = Stroke(width = 2f))
            drawLine(color = secondaryAccentColor, start = Offset(mpiX - 30f, mpiY), end = Offset(mpiX + 30f, mpiY), strokeWidth = 1.5f)
            drawLine(color = secondaryAccentColor, start = Offset(mpiX, mpiY - 30f), end = Offset(mpiX, mpiY + 30f), strokeWidth = 1.5f)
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
    isScannerMode: Boolean,
    mode: AnalysisMode,
    bulletRadiusPixels: Float,
    gridTertiaryColor: Color
) {
    activeTouchPos?.let { pos ->
        if (!isScannerMode) {
            if (mode == AnalysisMode.MARK_IMPACTS) {
                drawCircle(color = Color.Yellow, radius = bulletRadiusPixels, center = pos, style = Stroke(width = 3.5f))
                drawCircle(color = Color.Yellow, radius = 4f, center = pos)
                drawLine(color = Color.Yellow, start = Offset(pos.x - 36f, pos.y), end = Offset(pos.x + 36f, pos.y), strokeWidth = 2f)
                drawLine(color = Color.Yellow, start = Offset(pos.x, pos.y - 36f), end = Offset(pos.x, pos.y + 36f), strokeWidth = 2f)
            } else if (mode == AnalysisMode.SET_AIM_POINT) {
                drawCircle(color = gridTertiaryColor, radius = 30f, center = pos, style = Stroke(width = 3.5f))
                drawCircle(color = gridTertiaryColor, radius = 6f, center = pos)
                drawLine(color = gridTertiaryColor, start = Offset(pos.x - 45f, pos.y), end = Offset(pos.x + 45f, pos.y), strokeWidth = 2.5f)
                drawLine(color = gridTertiaryColor, start = Offset(pos.x, pos.y - 45f), end = Offset(pos.x, pos.y + 45f), strokeWidth = 2.5f)
            }
        }
    }
}
