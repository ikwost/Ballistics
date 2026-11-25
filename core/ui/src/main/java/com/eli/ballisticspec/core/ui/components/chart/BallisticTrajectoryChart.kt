package com.eli.ballisticspec.core.ui.components.chart

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTag
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTagVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.DenseTrajectoryPoint
import com.eli.ballisticspec.core.model.deviationUnitSymbol
import com.eli.ballisticspec.core.model.distanceUnitSymbol
import com.eli.ballisticspec.core.model.isMetric
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Modern Jetpack Compose exterior ballistics trajectory visualization chart.
 * Features animated trajectory curve, interactive touch scrub inspector, line-of-sight reference,
 * apex/zero indicator markers, and scope click corrections.
 */
@Composable
fun BallisticTrajectoryChart(
    result: BallisticTrajectoryResult,
    modifier: Modifier = Modifier,
    selectedCorrectionUnit: AngularCorrectionUnit = AngularCorrectionUnit.MOA
) {
    val densePoints = result.denseCurvePoints
    if (densePoints.isEmpty()) return

    val isMetric = result.params.unitSystem.isMetric
    val distanceSymbol = result.params.unitSystem.distanceUnitSymbol
    val devSymbol = result.params.unitSystem.deviationUnitSymbol

    val primaryColor = MaterialTheme.colorScheme.primary
    val riseColor = MaterialTheme.colorScheme.tertiary
    val dropColor = MaterialTheme.colorScheme.error
    val indicatorCenterColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    val textLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    val lineOfSightColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    val haptic = LocalHapticFeedback.current
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(result) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = BallisticMotion.telegramDecelSpring())
    }

    var inspectPoint by remember(result) { mutableStateOf<DenseTrajectoryPoint?>(null) }
    var retainedInspectPoint by remember(result) { mutableStateOf<DenseTrajectoryPoint?>(null) }
    var lastHapticDist by remember(result) { mutableFloatStateOf(-1f) }

    val densePath = remember { Path() }
    val riseFillPath = remember { Path() }
    val riseClipPath = remember { Path() }
    val dropClipPath = remember { Path() }

    val currentDensePoints by rememberUpdatedState(densePoints)

    fun findClosestPoint(targetDist: Float): DenseTrajectoryPoint? {
        val points = currentDensePoints
        if (points.isEmpty()) return null
        val idx = points.binarySearchBy(targetDist) { it.distance }
        val exactIdx = if (idx >= 0) {
            idx
        } else {
            val insertion = -idx - 1
            when {
                insertion <= 0 -> 0
                insertion >= points.size -> points.lastIndex
                else -> {
                    val prev = points[insertion - 1]
                    val next = points[insertion]
                    if (abs(prev.distance - targetDist) <= abs(next.distance - targetDist)) insertion - 1 else insertion
                }
            }
        }
        return points.getOrNull(exactIdx)
    }

    BallisticSpecCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        TrajectoryChartHeader(
            densePoints = densePoints.toImmutableList(),
            distanceSymbol = distanceSymbol,
            riseColor = riseColor,
            dropColor = dropColor,
            textLabelColor = textLabelColor
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
        ) {
            val textMeasurer = rememberTextMeasurer()
            val textStyle = TextStyle(
                color = textLabelColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            val losText = stringResource(R.string.line_of_sight_label)
            val labelLayoutCache = remember(result, textStyle, textMeasurer, losText, androidx.compose.ui.text.intl.LocaleList.current, java.util.Locale.getDefault(java.util.Locale.Category.FORMAT)) {
                object : LinkedHashMap<String, androidx.compose.ui.text.TextLayoutResult>(16, 0.75f, true) {
                    override fun removeEldestEntry(
                        eldest: MutableMap.MutableEntry<String, androidx.compose.ui.text.TextLayoutResult>?
                    ): Boolean = size > 64
                }
            }

            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .testTag("trajectory_plot")
                    .pointerInput(result) {
                        detectTapGestures { offset ->
                            val paddingLeft = 30.dp.toPx()
                            val paddingRight = 8.dp.toPx()
                            val drawWidth = size.width - (paddingLeft + paddingRight)
                            if (drawWidth > 0f) {
                                val maxDist = currentDensePoints.lastOrNull()?.distance ?: 300f
                                val clampedX = (offset.x - paddingLeft).coerceIn(0f, drawWidth)
                                val targetDist = (clampedX / drawWidth) * maxDist
                                val point = findClosestPoint(targetDist)
                                inspectPoint = point
                                if (point != null) {
                                    retainedInspectPoint = point
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }
                    .pointerInput(result) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val paddingLeft = 30.dp.toPx()
                                val paddingRight = 8.dp.toPx()
                                val drawWidth = size.width - (paddingLeft + paddingRight)
                                if (drawWidth > 0f) {
                                    val maxDist = currentDensePoints.lastOrNull()?.distance ?: 300f
                                    val clampedX = (offset.x - paddingLeft).coerceIn(0f, drawWidth)
                                    val targetDist = (clampedX / drawWidth) * maxDist
                                    val point = findClosestPoint(targetDist)
                                    inspectPoint = point
                                    if (point != null) {
                                        retainedInspectPoint = point
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        lastHapticDist = point.distance
                                    }
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val paddingLeft = 30.dp.toPx()
                                val paddingRight = 8.dp.toPx()
                                val drawWidth = size.width - (paddingLeft + paddingRight)
                                if (drawWidth > 0f) {
                                    val maxDist = currentDensePoints.lastOrNull()?.distance ?: 300f
                                    val clampedX = (change.position.x - paddingLeft).coerceIn(0f, drawWidth)
                                    val targetDist = (clampedX / drawWidth) * maxDist
                                    val newPoint = findClosestPoint(targetDist)
                                    inspectPoint = newPoint
                                    if (newPoint != null) {
                                        retainedInspectPoint = newPoint
                                        if (abs(newPoint.distance - lastHapticDist) >= 25f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            lastHapticDist = newPoint.distance
                                        }
                                    }
                                }
                            }
                        )
                    }
            )
 {
                val width = size.width
                val height = size.height

                val paddingLeft = 30.dp.toPx()
                val paddingRight = 8.dp.toPx()
                val paddingTop = 10.dp.toPx()
                val paddingBottom = 20.dp.toPx()

                val drawWidth = width - (paddingLeft + paddingRight)
                val drawHeight = height - (paddingTop + paddingBottom)

                val maxDist = (densePoints.maxOfOrNull { it.distance } ?: 300f).coerceAtLeast(10f)

                val getDev = { pt: DenseTrajectoryPoint ->
                    if (isMetric) pt.deviationCm else pt.deviationInches
                }

                val maxDev = (densePoints.maxOfOrNull { getDev(it) } ?: 5f).coerceAtLeast(2f)
                val minDev = (densePoints.minOfOrNull { getDev(it) } ?: -20f).coerceAtMost(-5f)

                val devRangeRaw = maxDev - minDev
                val paddedMaxDev = maxDev + (devRangeRaw * 0.04f)
                val paddedMinDev = minDev - (devRangeRaw * 0.04f)
                val devRange = (paddedMaxDev - paddedMinDev).coerceAtLeast(5f)

                val getXPx = { dist: Float ->
                    paddingLeft + (dist / maxDist) * drawWidth
                }

                val getYPx = { dev: Float ->
                    val norm = (dev - paddedMinDev) / devRange
                    paddingTop + (1f - norm) * drawHeight
                }

                val yZeroPx = getYPx(0f)

                // Grid Y Lines & Labels
                val yStepCount = 4
                for (i in 0..yStepCount) {
                    val devVal = paddedMinDev + (i * devRange / yStepCount)
                    val yPx = getYPx(devVal)

                    drawLine(
                        color = gridColor,
                        start = Offset(paddingLeft, yPx),
                        end = Offset(width - paddingRight, yPx),
                        strokeWidth = 1.dp.toPx()
                    )

                    val labelText = when {
                        abs(devVal) < 0.1f -> "0 $devSymbol"
                        devVal > 0f -> "+${"%.0f".format(devVal)}"
                        else -> "%.0f".format(devVal)
                    }
                    val textLayout = labelLayoutCache.getOrPut(labelText) {
                        textMeasurer.measure(labelText, style = textStyle)
                    }
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(paddingLeft - textLayout.size.width - 6.dp.toPx(), yPx - textLayout.size.height / 2f)
                    )
                }

                // Grid X Lines & Labels
                val xStepCount = 4
                for (i in 0..xStepCount) {
                    val distVal = (i * maxDist / xStepCount)
                    val xPx = getXPx(distVal)

                    drawLine(
                        color = gridColor,
                        start = Offset(xPx, paddingTop),
                        end = Offset(xPx, height - paddingBottom),
                        strokeWidth = 1.dp.toPx()
                    )

                    val xLabel = "${distVal.roundToInt()}$distanceSymbol"
                    val textLayout = labelLayoutCache.getOrPut(xLabel) {
                        textMeasurer.measure(xLabel, style = textStyle)
                    }
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(xPx - textLayout.size.width / 2f, height - paddingBottom + 4.dp.toPx())
                    )
                }

                // Line of Sight
                drawLine(
                    color = lineOfSightColor,
                    start = Offset(paddingLeft, yZeroPx),
                    end = Offset(width - paddingRight, yZeroPx),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                )

                val losStyleKey = "los_$losText"
                val losLabelLayout = labelLayoutCache.getOrPut(losStyleKey) {
                    textMeasurer.measure(losText, style = textStyle.copy(color = lineOfSightColor))
                }
                drawText(
                    textLayoutResult = losLabelLayout,
                    topLeft = Offset(width - paddingRight - losLabelLayout.size.width.toFloat(), yZeroPx - losLabelLayout.size.height.toFloat() - 2.dp.toPx())
                )

                val progressMaxDist = maxDist * animProgress.value
                var firstPt: DenseTrajectoryPoint? = null
                var lastPt: DenseTrajectoryPoint? = null
                var visibleCount = 0

                densePath.reset()
                riseFillPath.reset()
                riseClipPath.reset()
                dropClipPath.reset()

                for (pt in densePoints) {
                    if (pt.distance > progressMaxDist) break
                    if (visibleCount == 0) {
                        firstPt = pt
                        densePath.moveTo(getXPx(pt.distance), getYPx(getDev(pt)))
                    } else {
                        densePath.lineTo(getXPx(pt.distance), getYPx(getDev(pt)))
                    }
                    lastPt = pt
                    visibleCount++
                }

                if (visibleCount >= 2 && firstPt != null && lastPt != null) {
                    riseFillPath.addPath(densePath)
                    riseFillPath.lineTo(getXPx(lastPt.distance), yZeroPx)
                    riseFillPath.lineTo(getXPx(firstPt.distance), yZeroPx)
                    riseFillPath.close()

                    val clampedYZero = yZeroPx.coerceIn(paddingTop, height - paddingBottom)

                    riseClipPath.addRect(Rect(0f, 0f, width, clampedYZero))
                    clipPath(riseClipPath) {
                        drawPath(
                            path = riseFillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(riseColor.copy(alpha = 0.35f), riseColor.copy(alpha = 0.05f)),
                                startY = paddingTop,
                                endY = clampedYZero
                            )
                        )
                    }

                    dropClipPath.addRect(Rect(0f, clampedYZero, width, height))
                    clipPath(dropClipPath) {
                        drawPath(
                            path = riseFillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(dropColor.copy(alpha = 0.05f), dropColor.copy(alpha = 0.35f)),
                                startY = clampedYZero,
                                endY = height - paddingBottom
                            )
                        )
                    }

                    drawPath(
                        path = densePath,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Muzzle Indicator
                val muzzleX = getXPx(0f)
                val muzzleY = getYPx(if (isMetric) -result.params.sightHeightCm else -result.params.totalSightHeightInches)
                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = Offset(muzzleX, muzzleY)
                )

                // Key Trajectory Discrete Points
                for (pt in result.points) {
                    if (pt.distance > progressMaxDist) continue
                    val px = getXPx(pt.distance)
                    val py = getYPx(if (isMetric) pt.deviationCm else pt.deviationInches)

                    val dotColor = when {
                        pt.isZeroDistance -> primaryColor
                        (if (isMetric) pt.deviationCm else pt.deviationInches) >= 0f -> riseColor
                        else -> dropColor
                    }

                    val radius = if (pt.isZeroDistance) 6.dp.toPx() else 3.5f.dp.toPx()
                    drawCircle(
                        color = dotColor,
                        radius = radius,
                        center = Offset(px, py)
                    )

                    if (pt.isZeroDistance) {
                        drawCircle(
                            color = indicatorCenterColor,
                            radius = 2.5f.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }

                // Apex Marker
                val apexDist = result.apexDistance
                if (apexDist <= progressMaxDist) {
                    val apexPx = getXPx(apexDist)
                    val apexPy = getYPx(result.apexHeightDeviation)

                    drawCircle(
                        color = riseColor,
                        radius = 6.dp.toPx(),
                        center = Offset(apexPx, apexPy)
                    )
                    drawCircle(
                        color = indicatorCenterColor,
                        radius = 2.5f.dp.toPx(),
                        center = Offset(apexPx, apexPy)
                    )
                }

                // Active Touch Inspector Reticle
                inspectPoint?.let { pt ->
                    val ix = getXPx(pt.distance)
                    val iy = getYPx(getDev(pt))

                    drawLine(
                        color = primaryColor.copy(alpha = 0.7f),
                        start = Offset(ix, paddingTop),
                        end = Offset(ix, height - paddingBottom),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    drawLine(
                        color = primaryColor.copy(alpha = 0.7f),
                        start = Offset(paddingLeft, iy),
                        end = Offset(width - paddingRight, iy),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    drawCircle(
                        color = primaryColor.copy(alpha = 0.3f),
                        radius = 11.dp.toPx(),
                        center = Offset(ix, iy)
                    )
                    drawCircle(
                        color = primaryColor,
                        radius = 5.dp.toPx(),
                        center = Offset(ix, iy)
                    )
                    drawCircle(
                        color = indicatorCenterColor,
                        radius = 2.dp.toPx(),
                        center = Offset(ix, iy)
                    )
                }
            }

            // Animated Inspector Tooltip Callout
            val isLeft = (inspectPoint?.distance ?: retainedInspectPoint?.distance ?: 0f) > ((densePoints.lastOrNull()?.distance ?: 300f) / 2f)
            val horizontalBias by animateFloatAsState(
                targetValue = if (isLeft) -1f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "tooltip_alignment"
            )

            key(result) {
                AnimatedVisibility(
                    visible = inspectPoint != null,
                    enter = fadeIn() + scaleIn(initialScale = 0.95f),
                    exit = fadeOut() + scaleOut(targetScale = 0.95f),
                    modifier = Modifier.align(BiasAlignment(horizontalBias, -1f))
                ) {
                    retainedInspectPoint?.let { pt ->
                        TrajectoryInspectorCard(
                            point = pt,
                            isMetric = isMetric,
                            distanceSymbol = distanceSymbol,
                            devSymbol = devSymbol,
                            selectedCorrectionUnit = selectedCorrectionUnit,
                            riseColor = riseColor,
                            dropColor = dropColor,
                            onClose = { inspectPoint = null }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrajectoryChartHeader(
    densePoints: kotlinx.collections.immutable.ImmutableList<DenseTrajectoryPoint>,
    distanceSymbol: String,
    riseColor: Color,
    dropColor: Color,
    textLabelColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.chart_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val maxDistInt = densePoints.lastOrNull()?.distance?.roundToInt() ?: 300
            Text(
                text = stringResource(R.string.chart_subtitle_format, distanceSymbol, maxDistInt, distanceSymbol),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(riseColor)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.legend_rise), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = textLabelColor)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dropColor)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.legend_drop), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = textLabelColor)
            }
        }
    }
}

@Composable
private fun TrajectoryInspectorCard(
    point: DenseTrajectoryPoint,
    isMetric: Boolean,
    distanceSymbol: String,
    devSymbol: String,
    selectedCorrectionUnit: AngularCorrectionUnit,
    riseColor: Color,
    dropColor: Color,
    onClose: () -> Unit
) {
    val devVal = if (isMetric) point.deviationCm else point.deviationInches
    val devStr = when {
        abs(devVal) < 0.05f -> "0.0 $devSymbol"
        devVal > 0f -> "+${"%.1f".format(java.util.Locale.US, devVal)} $devSymbol"
        else -> "${"%.1f".format(java.util.Locale.US, devVal)} $devSymbol"
    }

    val scopeCorrStr = when (selectedCorrectionUnit) {
        AngularCorrectionUnit.MOA -> "${"%.1f".format(java.util.Locale.US, point.elevationMOA)} MOA"
        AngularCorrectionUnit.MIL -> "${"%.1f".format(java.util.Locale.US, point.elevationMIL)} MIL"
        AngularCorrectionUnit.CLICKS_MOA -> "${(point.elevationMOA / 0.25f).roundToInt()} clk"
        AngularCorrectionUnit.CLICKS_MIL -> "${(point.elevationMIL / 0.10f).roundToInt()} clk"
    }

    val velocityStr = if (isMetric) "${point.remainingVelocityMps.roundToInt()} m/s" else "${point.remainingVelocityFps.roundToInt()} fps"

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        modifier = Modifier.padding(top = 4.dp, start = 8.dp, end = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${point.distance.roundToInt()} $distanceSymbol",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = devStr,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (devVal >= 0f) riseColor else dropColor
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BallisticSpecTag(
                        label = scopeCorrStr,
                        variant = BallisticSpecTagVariant.PRIMARY
                    )
                    Text(
                        text = "$velocityStr • ${point.flightTimeMs.roundToInt()}ms",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    imageVector = BallisticIcons.Close,
                    contentDescription = stringResource(R.string.cd_ballistics_clear_inspection),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
