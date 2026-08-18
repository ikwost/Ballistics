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
import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.MoaDotStyle
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.util.TargetImageCoordinateUtil
import kotlin.math.hypot
import kotlin.math.roundToInt

private val SHADOW_COLOR = Color(0xBB000000)
private val PILL_BG_COLOR = Color(0xDD12131A)
private val SPREAD_BG_COLOR = Color(0xEE12131A)
private val POA_TEXT_STYLE = TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
private val SPREAD_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
private val MPI_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

/**
 * Draws aim points (POA), bullet impact markers, extreme spread lines/labels, and mean point of impact (MPI).
 */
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

    val p1 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP1?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)
    val p2 = TargetImageCoordinateUtil.normalizedToCanvasOrNull(calibration.referenceP2?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)
    val pixelsPerInch = if (p1 != null && p2 != null && calibration.referenceLengthInches > 0f) {
        hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()).toFloat() / calibration.referenceLengthInches
    } else {
        100f
    }

    val bulletRadiusPixels = (calibration.caliber.diameterInches * pixelsPerInch / 2f).coerceAtLeast(14f)

    groups.forEachIndexed { groupIdx, group ->
        val groupColor = Color(group.colorHex)
        val aimColor = aimDotColorOverride ?: groupColor
        val shotColor = shotDotColorOverride ?: groupColor
        val isActiveGroup = groupIdx == activeGroupIndex

        val screenAimPoint = TargetImageCoordinateUtil.normalizedToCanvasOrNull(group.aimPoint?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)

        screenAimPoint?.let { poa ->
            drawAimDotPoint(pos = poa, style = aimDotStyle, color = aimColor, shadowColor = SHADOW_COLOR, isActiveGroup = isActiveGroup)

            if (showImpactNumbers) {
                val poaTextLayout = textMeasurer.measure(
                    text = "POA ${group.name}",
                    style = POA_TEXT_STYLE
                )
                val pillW = poaTextLayout.size.width + 16f
                val pillH = poaTextLayout.size.height + 6f
                val pillTopLeft = Offset(poa.x + 56f, poa.y - 24f)
                val pillRect = Rect(pillTopLeft.x, pillTopLeft.y, pillTopLeft.x + pillW, pillTopLeft.y + pillH)
                drawRoundRect(color = PILL_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
                drawRoundRect(color = aimColor, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f), style = Stroke(width = 1.5f))
                drawText(textLayoutResult = poaTextLayout, topLeft = Offset(pillRect.left + 8f, pillRect.top + 3f))
            }
        }

        val screenImpacts: List<Offset> = group.impacts.map { imp ->
            TargetImageCoordinateUtil.normalizedToCanvas(imp.offset.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)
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
                        pathEffect = SPREAD_DASH_EFFECT
                    )

                    val dx = shotB.x - shotA.x
                    val dy = shotB.y - shotA.y
                    val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    var nx = -dy / len
                    var ny = dx / len
                    if (ny > 0f) { nx = -nx; ny = -ny }
                    val offsetDist = 28f
                    val esMid = Offset((shotA.x + shotB.x) / 2f + nx * offsetDist, (shotA.y + shotB.y) / 2f + ny * offsetDist)

                    val formattedMOA = (groupRes.extremeSpreadMOA * 100f).roundToInt() / 100f
                    val spreadText = "[${group.name}] ES: ${formattedMOA} MOA"
                    val spreadLayout = textMeasurer.measure(
                        text = spreadText,
                        style = POA_TEXT_STYLE
                    )

                    val pillW = spreadLayout.size.width + 16f
                    val pillH = spreadLayout.size.height + 6f
                    val pillRect = Rect(esMid.x - pillW / 2f, esMid.y - pillH / 2f, esMid.x + pillW / 2f, esMid.y + pillH / 2f)

                    drawRoundRect(color = SPREAD_BG_COLOR, topLeft = pillRect.topLeft, size = pillRect.size, cornerRadius = CornerRadius(8f, 8f))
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
                shadowColor = SHADOW_COLOR,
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
                    pathEffect = MPI_DASH_EFFECT
                )
            }

            drawMoaDotPoint(pos = mpiOffset, style = moaDotStyle, color = mpiColor, shadowColor = SHADOW_COLOR)
        }
    }
}

