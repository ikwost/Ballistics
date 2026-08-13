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
    textMeasurer: TextMeasurer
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
        // Black contrast shadow outlines
        drawCircle(color = shadowColor, radius = 42f, center = pos, style = Stroke(width = 6f))
        drawCircle(color = shadowColor, radius = 18f, center = pos, style = Stroke(width = 4f))
        drawCircle(color = shadowColor, radius = 7.5f, center = pos)
        drawLine(color = shadowColor, start = Offset(pos.x - 66f, pos.y), end = Offset(pos.x - 12f, pos.y), strokeWidth = 4.5f)
        drawLine(color = shadowColor, start = Offset(pos.x + 12f, pos.y), end = Offset(pos.x + 66f, pos.y), strokeWidth = 4.5f)
        drawLine(color = shadowColor, start = Offset(pos.x, pos.y - 66f), end = Offset(pos.x, pos.y - 12f), strokeWidth = 4.5f)
        drawLine(color = shadowColor, start = Offset(pos.x, pos.y + 12f), end = Offset(pos.x, pos.y + 66f), strokeWidth = 4.5f)

        // Accent reticle lines
        drawCircle(color = calibrationAccentColor, radius = 42f, center = pos, style = Stroke(width = 3.5f))
        drawCircle(color = calibrationAccentColor.copy(alpha = 0.6f), radius = 18f, center = pos, style = Stroke(width = 2f))
        drawCircle(color = calibrationAccentColor, radius = 6f, center = pos)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x - 66f, pos.y), end = Offset(pos.x - 12f, pos.y), strokeWidth = 2.5f)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x + 12f, pos.y), end = Offset(pos.x + 66f, pos.y), strokeWidth = 2.5f)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x, pos.y - 66f), end = Offset(pos.x, pos.y - 12f), strokeWidth = 2.5f)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x, pos.y + 12f), end = Offset(pos.x, pos.y + 66f), strokeWidth = 2.5f)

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

    p2?.let { pos ->
        // Black contrast shadow outlines
        drawCircle(color = shadowColor, radius = 42f, center = pos, style = Stroke(width = 6f))
        drawCircle(color = shadowColor, radius = 18f, center = pos, style = Stroke(width = 4f))
        drawCircle(color = shadowColor, radius = 7.5f, center = pos)
        drawLine(color = shadowColor, start = Offset(pos.x - 66f, pos.y), end = Offset(pos.x - 12f, pos.y), strokeWidth = 4.5f)
        drawLine(color = shadowColor, start = Offset(pos.x + 12f, pos.y), end = Offset(pos.x + 66f, pos.y), strokeWidth = 4.5f)
        drawLine(color = shadowColor, start = Offset(pos.x, pos.y - 66f), end = Offset(pos.x, pos.y - 12f), strokeWidth = 4.5f)
        drawLine(color = shadowColor, start = Offset(pos.x, pos.y + 12f), end = Offset(pos.x, pos.y + 66f), strokeWidth = 4.5f)

        // Accent reticle lines
        drawCircle(color = calibrationAccentColor, radius = 42f, center = pos, style = Stroke(width = 3.5f))
        drawCircle(color = calibrationAccentColor.copy(alpha = 0.6f), radius = 18f, center = pos, style = Stroke(width = 2f))
        drawCircle(color = calibrationAccentColor, radius = 6f, center = pos)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x - 66f, pos.y), end = Offset(pos.x - 12f, pos.y), strokeWidth = 2.5f)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x + 12f, pos.y), end = Offset(pos.x + 66f, pos.y), strokeWidth = 2.5f)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x, pos.y - 66f), end = Offset(pos.x, pos.y - 12f), strokeWidth = 2.5f)
        drawLine(color = calibrationAccentColor, start = Offset(pos.x, pos.y + 12f), end = Offset(pos.x, pos.y + 66f), strokeWidth = 2.5f)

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

    if (p1 != null && p2 != null) {
        drawLine(color = shadowColor, start = p1, end = p2, strokeWidth = 5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f))
        drawLine(color = calibrationAccentColor, start = p1, end = p2, strokeWidth = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f))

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
        val isActiveGroup = groupIdx == activeGroupIndex

        val screenAimPoint = TargetImageCoordinateUtil.normalizedToCanvasOrNull(group.aimPoint, bitmapW, bitmapH, canvasWidth, canvasHeight)

        screenAimPoint?.let { poa ->
            // Tactical 4-tick scope diamond reticle
            val r = 48f
            val dPath = Path().apply {
                moveTo(poa.x, poa.y - r)
                lineTo(poa.x + r, poa.y)
                lineTo(poa.x, poa.y + r)
                lineTo(poa.x - r, poa.y)
                close()
            }

            // Shadow outline
            drawPath(path = dPath, color = shadowColor, style = Stroke(width = if (isActiveGroup) 6f else 4f))
            drawCircle(color = shadowColor, radius = 7.5f, center = poa)
            drawLine(color = shadowColor, start = Offset(poa.x - 72f, poa.y), end = Offset(poa.x - 18f, poa.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(poa.x + 18f, poa.y), end = Offset(poa.x + 72f, poa.y), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(poa.x, poa.y - 72f), end = Offset(poa.x, poa.y - 18f), strokeWidth = 4.5f)
            drawLine(color = shadowColor, start = Offset(poa.x, poa.y + 18f), end = Offset(poa.x, poa.y + 72f), strokeWidth = 4.5f)

            // Accent diamond scope reticle
            drawPath(path = dPath, color = groupColor, style = Stroke(width = if (isActiveGroup) 3.5f else 2f))
            drawCircle(color = groupColor, radius = 6f, center = poa)
            drawLine(color = groupColor, start = Offset(poa.x - 72f, poa.y), end = Offset(poa.x - 18f, poa.y), strokeWidth = 2.5f)
            drawLine(color = groupColor, start = Offset(poa.x + 18f, poa.y), end = Offset(poa.x + 72f, poa.y), strokeWidth = 2.5f)
            drawLine(color = groupColor, start = Offset(poa.x, poa.y - 72f), end = Offset(poa.x, poa.y - 18f), strokeWidth = 2.5f)
            drawLine(color = groupColor, start = Offset(poa.x, poa.y + 18f), end = Offset(poa.x, poa.y + 72f), strokeWidth = 2.5f)

            val poaTextLayout = textMeasurer.measure(
                text = "POA ${group.name}",
                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            val pillW = poaTextLayout.size.width + 16f
            val pillH = poaTextLayout.size.height + 6f
            val pillTopLeft = Offset(poa.x + 56f, poa.y - 24f)
            val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
            drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
            drawText(textLayoutResult = poaTextLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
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
                        color = groupColor,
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
                    drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
                    drawText(textLayoutResult = spreadLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
                }
            }
        }

        screenImpacts.forEachIndexed { index, impactPos ->
            drawCircle(
                color = shadowColor,
                radius = bulletRadiusPixels,
                center = impactPos,
                style = Stroke(width = if (isActiveGroup) 5f else 3.5f)
            )
            drawCircle(
                color = groupColor,
                radius = bulletRadiusPixels,
                center = impactPos,
                style = Stroke(width = if (isActiveGroup) 3f else 2.0f)
            )
            drawCircle(color = Color.Yellow, radius = 5f, center = impactPos)
            drawCircle(color = shadowColor, radius = 2f, center = impactPos)

            val numberText = "${group.name}${index + 1}"
            val labelLayout = textMeasurer.measure(
                text = numberText,
                style = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            )
            val pillW = labelLayout.size.width + 12f
            val pillH = labelLayout.size.height + 4f
            val pillTopLeft = Offset(impactPos.x + bulletRadiusPixels + 4f, impactPos.y - bulletRadiusPixels - 12f)
            val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
            drawRoundRect(color = Color(0xDD12131A), topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f))
            drawRoundRect(color = groupColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(6f, 6f), style = Stroke(width = 1.0f))
            drawText(
                textLayoutResult = labelLayout,
                topLeft = Offset(pillRect.left + 6f, pillRect.top + 2f)
            )
        }

        if (group.result != null && screenImpacts.isNotEmpty()) {
            val mpiX = screenImpacts.map { it.x.toDouble() }.average().toFloat()
            val mpiY = screenImpacts.map { it.y.toDouble() }.average().toFloat()
            val mpiOffset = Offset(mpiX, mpiY)

            screenAimPoint?.let { poa ->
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
    zoomScale: Float = 1.0f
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

    // Convert screen touchPos to raw bitmap pixel coordinates
    val bmX = (touchPos.x - imgLeft) / displayScale
    val bmY = (touchPos.y - imgTop) / displayScale

    // Loupe Lens dimensions & dynamic top corner position
    val loupeRadius = 130f
    val loupeMargin = 24f
    val loupeCenterX = loupeCenterXOverride ?: if (touchPos.x > canvasWidth / 2f) {
        loupeRadius + loupeMargin
    } else {
        canvasWidth - loupeRadius - loupeMargin
    }
    val loupeCenterY = loupeRadius + loupeMargin
    val loupeCenter = Offset(loupeCenterX, loupeCenterY)

    // Relative 3.0x Optical zoom crop size from raw bitmap
    val effectiveZoom = 3.0f * zoomScale.coerceAtLeast(1.0f)
    val cropW = ((loupeRadius * 2f) / displayScale) / effectiveZoom
    val cropH = ((loupeRadius * 2f) / displayScale) / effectiveZoom
    val srcX = (bmX - cropW / 2f).coerceIn(0f, (imgW - cropW).coerceAtLeast(0f)).toInt()
    val srcY = (bmY - cropH / 2f).coerceIn(0f, (imgH - cropH).coerceAtLeast(0f)).toInt()
    val srcWidth = cropW.toInt().coerceAtLeast(1)
    val srcHeight = cropH.toInt().coerceAtLeast(1)

    // Dynamic mode-colored reticle
    val activeGroup = groups.getOrNull(activeGroupIndex)
    val reticleColor = if (isScannerMode) {
        gridTertiaryColor
    } else {
        when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> calibrationAccentColor
            AnalysisMode.SET_AIM_POINT -> activeGroup?.let { Color(it.colorHex) } ?: calibrationAccentColor
            AnalysisMode.MARK_IMPACTS -> activeGroup?.let { Color(it.colorHex) } ?: Color(0xFFFFD600)
        }
    }

    // Context title label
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

    // Clip lens to circular path
    val loupePath = Path().apply {
        addOval(Rect(loupeCenter, loupeRadius))
    }

    drawContext.canvas.save()
    drawContext.canvas.clipPath(loupePath)

    // Draw dark lens background
    drawCircle(color = Color(0xFF10121A), radius = loupeRadius, center = loupeCenter)

    // Draw magnified image slice
    drawImage(
        image = bitmap,
        srcOffset = IntOffset(srcX, srcY),
        srcSize = IntSize(srcWidth, srcHeight),
        dstOffset = IntOffset((loupeCenter.x - loupeRadius).toInt(), (loupeCenter.y - loupeRadius).toInt()),
        dstSize = IntSize((loupeRadius * 2f).toInt(), (loupeRadius * 2f).toInt())
    )

    // Draw micro fine reticle inside lens
    val shadowColor = Color.Black
    val lineLen = 36f
    val gapLen = 6f
    val strokeW = 2.0f

    // Shadow crosshairs
    drawLine(color = shadowColor, start = Offset(loupeCenter.x - lineLen, loupeCenter.y + 1f), end = Offset(loupeCenter.x - gapLen, loupeCenter.y + 1f), strokeWidth = strokeW + 1.5f)
    drawLine(color = shadowColor, start = Offset(loupeCenter.x + gapLen, loupeCenter.y + 1f), end = Offset(loupeCenter.x + lineLen, loupeCenter.y + 1f), strokeWidth = strokeW + 1.5f)
    drawLine(color = shadowColor, start = Offset(loupeCenter.x + 1f, loupeCenter.y - lineLen), end = Offset(loupeCenter.x + 1f, loupeCenter.y - gapLen), strokeWidth = strokeW + 1.5f)
    drawLine(color = shadowColor, start = Offset(loupeCenter.x + 1f, loupeCenter.y + gapLen), end = Offset(loupeCenter.x + 1f, loupeCenter.y + lineLen), strokeWidth = strokeW + 1.5f)

    // Mode-colored crosshairs
    drawLine(color = reticleColor, start = Offset(loupeCenter.x - lineLen, loupeCenter.y), end = Offset(loupeCenter.x - gapLen, loupeCenter.y), strokeWidth = strokeW)
    drawLine(color = reticleColor, start = Offset(loupeCenter.x + gapLen, loupeCenter.y), end = Offset(loupeCenter.x + lineLen, loupeCenter.y), strokeWidth = strokeW)
    drawLine(color = reticleColor, start = Offset(loupeCenter.x, loupeCenter.y - lineLen), end = Offset(loupeCenter.x, loupeCenter.y - gapLen), strokeWidth = strokeW)
    drawLine(color = reticleColor, start = Offset(loupeCenter.x, loupeCenter.y + gapLen), end = Offset(loupeCenter.x, loupeCenter.y + lineLen), strokeWidth = strokeW)

    // Center precision pin dot
    drawCircle(color = shadowColor, radius = 4.5f, center = loupeCenter)
    drawCircle(color = reticleColor, radius = 2.5f, center = loupeCenter)

    drawContext.canvas.restore()

    // Draw lens border & shadow halo
    drawCircle(color = Color(0x66000000), radius = loupeRadius + 3f, center = loupeCenter, style = Stroke(width = 6f))
    drawCircle(color = Color(0xFF1E212B), radius = loupeRadius, center = loupeCenter, style = Stroke(width = 4f))
    drawCircle(color = reticleColor, radius = loupeRadius - 1f, center = loupeCenter, style = Stroke(width = 2.5f))

    // Draw top context header pill inside top of Loupe lens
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
