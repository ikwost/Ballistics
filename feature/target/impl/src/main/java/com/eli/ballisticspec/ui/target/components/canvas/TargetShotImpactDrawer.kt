package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.ui.toOffset
import com.eli.ballisticspec.ui.target.util.TargetImageCoordinateUtil
import com.eli.ballisticspec.ui.target.util.TargetZoomMetrics
import kotlin.math.hypot
import kotlin.math.roundToInt


private val SPREAD_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
private val MPI_DASH_EFFECT = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

/** Localized formatters invoked only after the corresponding drawing guards pass. */
data class ShotGroupBadgeLabels(val pointOfAim: () -> String, val extremeSpread: (Float) -> String)

/**
 * Draws aim points (POA), bullet impact markers, extreme spread lines/labels, and mean point of impact (MPI).
 */
fun DrawScope.drawShotGroupsOverlay(
    targetBitmap: ImageBitmap?,
    isScannerMode: Boolean,
    groups: List<ShotGroup>,
    groupBadgeLabels: List<ShotGroupBadgeLabels>,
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
    showImpactNumbers: Boolean = true,
    isDragging: Boolean = false,
    zoomScale: Float = 1.0f
) {
    if (targetBitmap == null || isScannerMode) return

    val metrics = TargetZoomMetrics.of(zoomScale)
    val dotScale = metrics.dotScale
    val shouldShowBadges = showImpactNumbers && !isDragging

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

    val bulletRadiusPixels = if (p1 != null && p2 != null && calibration.referenceLengthInches > 0f) {
        (calibration.caliber.diameterInches * pixelsPerInch / 2f).coerceAtLeast(4f)
    } else {
        14f
    }
    val badgeFontSize = metrics.badgeFontSize(11f)

    groups.forEachIndexed { groupIdx, group ->
        val groupColor = Color(group.colorHex)
        val aimColor = aimDotColorOverride ?: groupColor
        val shotColor = shotDotColorOverride ?: groupColor
        val isActiveGroup = groupIdx == activeGroupIndex

        val screenAimPoint = TargetImageCoordinateUtil.normalizedToCanvasOrNull(group.aimPoint?.toOffset(), bitmapW, bitmapH, canvasWidth, canvasHeight)

        screenAimPoint?.let { poa ->
            drawAimDotPoint(pos = poa, style = aimDotStyle, color = aimColor, shadowColor = CANVAS_SHADOW_COLOR, isActiveGroup = isActiveGroup, scale = dotScale)

            if (shouldShowBadges) {
                val poaClearance = (48f * dotScale) + metrics.screenPxToCanvas(18f)
                val pillTopLeft = Offset(poa.x + metrics.screenPxToCanvas(24f), poa.y - poaClearance)
                drawCanvasTopLeftPillBadge(
                    topLeft = pillTopLeft,
                    text = groupBadgeLabels[groupIdx].pointOfAim(),
                    textMeasurer = textMeasurer,
                    fontSize = badgeFontSize,
                    borderColor = aimColor,
                    metrics = metrics
                )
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
                    val spreadDash = if (dotScale < 0.99f) PathEffect.dashPathEffect(floatArrayOf(14f * dotScale, 10f * dotScale), 0f) else SPREAD_DASH_EFFECT
                    val spreadStroke = if (isActiveGroup) (3f * dotScale).coerceAtLeast(1.0f) else (1.5f * dotScale).coerceAtLeast(0.8f)

                    drawLine(
                        color = shotColor,
                        start = shotA,
                        end = shotB,
                        strokeWidth = spreadStroke,
                        pathEffect = spreadDash
                    )

                    if (shouldShowBadges) {
                        val dx = shotB.x - shotA.x
                        val dy = shotB.y - shotA.y
                        val len = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                        var nx = -dy / len
                        var ny = dx / len
                        if (ny > 0f) { nx = -nx; ny = -ny }
                        val offsetDist = metrics.screenPxToCanvas(24f)
                        val esMid = Offset((shotA.x + shotB.x) / 2f + nx * offsetDist, (shotA.y + shotB.y) / 2f + ny * offsetDist)

                        val formattedMOA = (groupRes.extremeSpreadMOA * 100f).roundToInt() / 100f
                        val spreadText = groupBadgeLabels[groupIdx].extremeSpread(formattedMOA)

                        drawCanvasPillBadge(
                            center = esMid,
                            text = spreadText,
                            textMeasurer = textMeasurer,
                            fontSize = badgeFontSize,
                            borderColor = shotColor,
                            metrics = metrics,
                            backgroundColor = CANVAS_PILL_MID_BG_COLOR,
                            padH = metrics.screenPxToCanvas(10f),
                            padV = metrics.screenPxToCanvas(4f)
                        )
                    }
                }
            }
        }

        screenImpacts.forEachIndexed { index, impactPos ->
            drawShotDotPoint(
                pos = impactPos,
                style = shotDotStyle,
                groupColor = shotColor,
                shadowColor = CANVAS_SHADOW_COLOR,
                bulletRadiusPixels = bulletRadiusPixels,
                isActiveGroup = isActiveGroup,
                index = index,
                groupName = group.name,
                textMeasurer = textMeasurer,
                showImpactNumbers = shouldShowBadges,
                scale = dotScale
            )
        }

        if (group.result != null && screenImpacts.isNotEmpty()) {
            var sumX = 0.0
            var sumY = 0.0
            for (impact in screenImpacts) {
                sumX += impact.x
                sumY += impact.y
            }
            val mpiX = (sumX / screenImpacts.size).toFloat()
            val mpiY = (sumY / screenImpacts.size).toFloat()
            val mpiOffset = Offset(mpiX, mpiY)
            val mpiColor = moaDotColorOverride ?: secondaryAccentColor

            screenAimPoint?.let { poa ->
                val mpiDash = if (dotScale < 0.99f) PathEffect.dashPathEffect(floatArrayOf(10f * dotScale, 8f * dotScale), 0f) else MPI_DASH_EFFECT
                drawLine(
                    color = mpiColor,
                    start = poa,
                    end = mpiOffset,
                    strokeWidth = (2f * dotScale).coerceAtLeast(0.8f),
                    pathEffect = mpiDash
                )
            }

            drawMoaDotPoint(pos = mpiOffset, style = moaDotStyle, color = mpiColor, shadowColor = CANVAS_SHADOW_COLOR, scale = dotScale)
        }
    }
}
