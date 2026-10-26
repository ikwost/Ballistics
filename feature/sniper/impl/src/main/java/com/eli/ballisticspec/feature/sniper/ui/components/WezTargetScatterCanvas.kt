package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.HorizontalParetoBreakdown
import com.eli.ballisticspec.core.model.TargetContour
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.VerticalParetoBreakdown
import com.eli.ballisticspec.core.model.WezConfidenceEllipse
import com.eli.ballisticspec.core.model.WezSimulationResult
import kotlin.math.max
import kotlin.math.min

// -----------------------------------------------------------------------------
// VIEW 1: SCATTER PLOT CANVAS + CONFIDENCE DISPERSION ELLIPSES
// -----------------------------------------------------------------------------
@Composable
internal fun WezScatterPlotCanvas(
    simulationResult: WezSimulationResult,
    targetDimensions: TargetDimensions,
    modifier: Modifier = Modifier
) {
    val targetFillColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val targetBorderColor = MaterialTheme.colorScheme.outline
    val hitColor = MaterialTheme.colorScheme.primary
    val missColor = MaterialTheme.colorScheme.error.copy(alpha = 0.40f)
    val centerLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
    val ellipse50Color = MaterialTheme.colorScheme.tertiary
    val ellipse90Color = MaterialTheme.colorScheme.error.copy(alpha = 0.70f)
    val packed = simulationResult.impactCoordinatesPacked
    val centroid = remember(packed) { validatedWezCentroid(packed) }
    val targetContour = remember(targetDimensions) { TargetContour.prepare(targetDimensions) }
    val scratchPath = remember { Path() }

    Canvas(modifier = modifier.testTag("wez_target_plot")) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxTargetDimCm = max(targetDimensions.widthCm.toDouble(), targetDimensions.heightCm.toDouble()).coerceAtLeast(40.0)
        val viewExtentCm = maxTargetDimCm * 2.2
        val pixelsPerCm = size.minDimension.toDouble() / viewExtentCm

        // Crosshairs
        drawLine(centerLineColor, Offset(center.x, 0f), Offset(center.x, size.height), 1.dp.toPx())
        drawLine(centerLineColor, Offset(0f, center.y), Offset(size.width, center.y), 1.dp.toPx())

        // Shared projected app template; unsupported geometry suppresses only the target.
        if (targetContour != null) {
            val halfW = (targetContour.projectedHalfWidthCm * pixelsPerCm).toFloat()
            val halfH = (targetContour.halfHeightCm * pixelsPerCm).toFloat()
            if (targetContour.isEllipse) {
                val topLeft = Offset(center.x - halfW, center.y - halfH)
                val targetSize = Size(halfW * 2f, halfH * 2f)
                drawOval(targetFillColor, topLeft, targetSize)
                drawOval(targetBorderColor, topLeft, targetSize, style = Stroke(1.5.dp.toPx()))
            } else {
                scratchPath.rewind()
                for (i in 0 until targetContour.vertexCount) {
                    val x = center.x + (targetContour.vertexX(i) * halfW).toFloat()
                    val y = center.y - (targetContour.vertexY(i) * halfH).toFloat()
                    if (i == 0) scratchPath.moveTo(x, y) else scratchPath.lineTo(x, y)
                }
                scratchPath.close()
                drawPath(scratchPath, targetFillColor)
                drawPath(scratchPath, targetBorderColor, style = Stroke(1.5.dp.toPx()))
            }
        }

        // Each ellipse has its own validated geometry and signed local-frame rotation.
        fun drawEllipse(ellipse: WezConfidenceEllipse, color: Color) {
            val mean = centroid ?: return
            val projected = projectWezEllipse(mean, ellipse, center.x.toDouble(), center.y.toDouble(), pixelsPerCm) ?: return
            if (projected.isLine) {
                drawLine(color, Offset(projected.lineStartX, projected.lineStartY),
                    Offset(projected.lineEndX, projected.lineEndY), 1.5.dp.toPx())
            } else {
                withTransform({
                    translate(projected.centerX, projected.centerY)
                    rotate(projected.canvasAngleDeg, pivot = Offset.Zero)
                }) {
                    drawOval(color, Offset(projected.localLeft, projected.localTop),
                        Size(projected.fullWidthPx, projected.fullHeightPx), style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        drawEllipse(simulationResult.ellipse90, ellipse90Color)
        drawEllipse(simulationResult.ellipse50, ellipse50Color)

        // Draw Monte Carlo Dispersion Impact Dots
        val numPoints = packed.size / 2

        for (i in 0 until numPoints) {
            val xCm = packed[i * 2]
            val yCm = packed[i * 2 + 1]
            val isHit = targetContour?.contains(xCm, yCm) ?: false

            val px = center.x + (xCm * pixelsPerCm).toFloat()
            val py = center.y - (yCm * pixelsPerCm).toFloat()

            if (px in 0f..size.width && py in 0f..size.height) {
                drawCircle(
                    color = if (isHit) hitColor else missColor,
                    radius = if (isHit) 2.2.dp.toPx() else 1.6.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// VIEW 2: HORIZONTAL PARETO CANVAS
// -----------------------------------------------------------------------------
@Composable
internal fun WezHorizontalParetoCanvas(
    pareto: HorizontalParetoBreakdown,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val cumLineColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    val items = remember(pareto) {
        listOf(
            "Wind Spd" to pareto.windSpeedPercent,
            "Wind Ang" to pareto.windAnglePercent,
            "Cant" to pareto.cantPercent,
            "Rifle" to pareto.riflePrecisionPercent,
            "Azimuth" to pareto.azimuthCoriolisPercent
        )
    }
    val cumPath = remember { Path() }

    Canvas(modifier = modifier) {
        val barWidth = (size.width / items.size) * 0.65f
        val gap = (size.width / items.size) * 0.35f
        val maxBarH = size.height * 0.85f

        // 100% threshold line
        drawLine(outlineColor, Offset(0f, size.height - maxBarH), Offset(size.width, size.height - maxBarH), 1.dp.toPx())

        var cumPercent = 0f
        cumPath.rewind()

        items.forEachIndexed { index, pair ->
            val pct = pair.second
            cumPercent += pct
            val barH = (pct / 100f) * maxBarH
            val x = index * (barWidth + gap) + gap / 2f
            val y = size.height - barH

            // Bar
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            // Cumulative curve line point
            val cumY = size.height - (min(100f, cumPercent) / 100f) * maxBarH
            val pointX = x + barWidth / 2f
            if (index == 0) cumPath.moveTo(pointX, cumY) else cumPath.lineTo(pointX, cumY)

            drawCircle(cumLineColor, radius = 3.dp.toPx(), center = Offset(pointX, cumY))
        }

        drawPath(cumPath, cumLineColor, style = Stroke(2.dp.toPx()))
    }
}

// -----------------------------------------------------------------------------
// VIEW 3: VERTICAL PARETO CANVAS
// -----------------------------------------------------------------------------
@Composable
internal fun WezVerticalParetoCanvas(
    pareto: VerticalParetoBreakdown,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.tertiary
    val cumLineColor = MaterialTheme.colorScheme.error
    val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    val items = remember(pareto) {
        listOf(
            "Range" to pareto.rangeErrorPercent,
            "MV SD" to pareto.muzzleVelocityPercent,
            "AJ" to pareto.aerodynamicJumpPercent,
            "BC SD" to pareto.dragFactorPercent,
            "Temp" to pareto.temperaturePercent,
            "Press" to pareto.pressurePercent,
            "Incline" to pareto.inclinationPercent,
            "Rifle" to pareto.riflePrecisionPercent,
            "Eötvös" to pareto.eotvosAzimuthPercent
        )
    }
    val cumPath = remember { Path() }

    Canvas(modifier = modifier) {
        val barWidth = (size.width / items.size) * 0.65f
        val gap = (size.width / items.size) * 0.35f
        val maxBarH = size.height * 0.85f

        drawLine(outlineColor, Offset(0f, size.height - maxBarH), Offset(size.width, size.height - maxBarH), 1.dp.toPx())

        var cumPercent = 0f
        cumPath.rewind()

        items.forEachIndexed { index, pair ->
            val pct = pair.second
            cumPercent += pct
            val barH = (pct / 100f) * maxBarH
            val x = index * (barWidth + gap) + gap / 2f
            val y = size.height - barH

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )

            val cumY = size.height - (min(100f, cumPercent) / 100f) * maxBarH
            val pointX = x + barWidth / 2f
            if (index == 0) cumPath.moveTo(pointX, cumY) else cumPath.lineTo(pointX, cumY)

            drawCircle(cumLineColor, radius = 2.5.dp.toPx(), center = Offset(pointX, cumY))
        }

        drawPath(cumPath, cumLineColor, style = Stroke(2.dp.toPx()))
    }
}
