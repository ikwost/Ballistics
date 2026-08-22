package com.eli.testai.ui.ballistics.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.core.common.R
import com.eli.testai.core.model.AngularCorrectionUnit
import com.eli.testai.core.model.BallisticTrajectoryResult
import com.eli.testai.core.model.DenseTrajectoryPoint
import com.eli.testai.core.model.deviationUnitSymbol
import com.eli.testai.core.model.distanceUnitSymbol
import com.eli.testai.core.model.isMetric
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Modern Jetpack Compose Canvas rendering exterior bullet trajectory.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BallisticTrajectoryChartCanvas(
    result: BallisticTrajectoryResult,
    modifier: Modifier = Modifier,
    selectedCorrectionUnit: AngularCorrectionUnit = AngularCorrectionUnit.MOA
) {
    val isMetric = result.params.unitSystem.isMetric
    val distanceSymbol = result.params.unitSystem.distanceUnitSymbol
    val devSymbol = result.params.unitSystem.deviationUnitSymbol

    val primaryColor = MaterialTheme.colorScheme.primary
    val riseColor = Color(0xFF2E7D32)
    val dropColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    val textLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    val lineOfSightColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    val densePoints = result.denseCurvePoints
    if (densePoints.isEmpty()) return

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(result) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(durationMillis = 600))
    }

    var inspectPoint by remember { mutableStateOf<DenseTrajectoryPoint?>(null) }
    var retainedInspectPoint by remember { mutableStateOf<DenseTrajectoryPoint?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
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
                val maxDistInt = densePoints.lastOrNull()?.distance?.toInt() ?: 300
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
                        modifier = Modifier.size(8.dp).clip(CircleShape).background(riseColor)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.legend_rise), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = textLabelColor)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(8.dp).clip(CircleShape).background(dropColor)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.legend_drop), style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = textLabelColor)
                }
            }
        }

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

            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(densePoints) {
                        fun updateInspectionPoint(touchX: Float, width: Float, paddingLeft: Float, paddingRight: Float) {
                            val drawWidth = width - (paddingLeft + paddingRight)
                            if (drawWidth <= 0f) return
                            val maxDist = densePoints.lastOrNull()?.distance ?: 300f
                            val clampedX = (touchX - paddingLeft).coerceIn(0f, drawWidth)
                            val targetDist = (clampedX / drawWidth) * maxDist
                            inspectPoint = densePoints.minByOrNull { abs(it.distance - targetDist) }
                        }

                        detectTapGestures { offset ->
                            updateInspectionPoint(offset.x, size.width.toFloat(), 30.dp.toPx(), 8.dp.toPx())
                        }
                    }
                    .pointerInput(densePoints) {
                        fun updateInspectionPoint(touchX: Float, width: Float, paddingLeft: Float, paddingRight: Float) {
                            val drawWidth = width - (paddingLeft + paddingRight)
                            if (drawWidth <= 0f) return
                            val maxDist = densePoints.lastOrNull()?.distance ?: 300f
                            val clampedX = (touchX - paddingLeft).coerceIn(0f, drawWidth)
                            val targetDist = (clampedX / drawWidth) * maxDist
                            val newPoint = densePoints.minByOrNull { abs(it.distance - targetDist) }
                            inspectPoint = newPoint
                            if (newPoint != null) {
                                retainedInspectPoint = newPoint
                            }
                        }

                        detectDragGestures { change, _ ->
                            change.consume()
                            updateInspectionPoint(change.position.x, size.width.toFloat(), 30.dp.toPx(), 8.dp.toPx())
                        }
                    }
            ) {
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
                    val textLayout = textMeasurer.measure(labelText, style = textStyle)
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(paddingLeft - textLayout.size.width - 6.dp.toPx(), yPx - textLayout.size.height / 2f)
                    )
                }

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

                    val xLabel = "${distVal.toInt()}$distanceSymbol"
                    val textLayout = textMeasurer.measure(xLabel, style = textStyle)
                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = Offset(xPx - textLayout.size.width / 2f, height - paddingBottom + 4.dp.toPx())
                    )
                }

                drawLine(
                    color = lineOfSightColor,
                    start = Offset(paddingLeft, yZeroPx),
                    end = Offset(width - paddingRight, yZeroPx),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                )

                val losLabelLayout = textMeasurer.measure(losText, style = textStyle.copy(color = lineOfSightColor))
                drawText(
                    textLayoutResult = losLabelLayout,
                    topLeft = Offset(width - paddingRight - losLabelLayout.size.width.toFloat(), yZeroPx - losLabelLayout.size.height.toFloat() - 2.dp.toPx())
                )

                val progressMaxDist = maxDist * animProgress.value
                val visibleDensePoints = densePoints.filter { it.distance <= progressMaxDist }

                if (visibleDensePoints.size >= 2) {
                    val densePath = Path()
                    val firstPt = visibleDensePoints.first()
                    densePath.moveTo(getXPx(firstPt.distance), getYPx(getDev(firstPt)))

                    for (i in 1 until visibleDensePoints.size) {
                        val pt = visibleDensePoints[i]
                        densePath.lineTo(getXPx(pt.distance), getYPx(getDev(pt)))
                    }

                    val riseFillPath = Path().apply { addPath(densePath) }
                    val lastPt = visibleDensePoints.last()
                    riseFillPath.lineTo(getXPx(lastPt.distance), yZeroPx)
                    riseFillPath.lineTo(getXPx(firstPt.distance), yZeroPx)
                    riseFillPath.close()

                    val riseClipRect = Rect(0f, 0f, width, yZeroPx)
                    clipPath(Path().apply { addRect(riseClipRect) }) {
                        drawPath(
                            path = riseFillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(riseColor.copy(alpha = 0.35f), riseColor.copy(alpha = 0.05f)),
                                startY = paddingTop,
                                endY = yZeroPx
                            )
                        )
                    }

                    val dropClipRect = Rect(0f, yZeroPx, width, height)
                    clipPath(Path().apply { addRect(dropClipRect) }) {
                        drawPath(
                            path = riseFillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(dropColor.copy(alpha = 0.05f), dropColor.copy(alpha = 0.35f)),
                                startY = yZeroPx,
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

                val muzzleX = getXPx(0f)
                val muzzleY = getYPx(if (isMetric) -result.params.sightHeightCm else -result.params.totalSightHeightInches)
                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = Offset(muzzleX, muzzleY)
                )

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
                            color = Color.White,
                            radius = 2.5f.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }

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
                        color = Color.White,
                        radius = 2.5f.dp.toPx(),
                        center = Offset(apexPx, apexPy)
                    )
                }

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
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = Offset(ix, iy)
                    )
                }
            }

            val isLeft = (inspectPoint?.distance ?: retainedInspectPoint?.distance ?: 0f) > ((densePoints.lastOrNull()?.distance ?: 300f) / 2f)
            val horizontalBias by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (isLeft) -1f else 1f,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessLow
                ),
                label = "tooltip_alignment"
            )

            androidx.compose.animation.AnimatedVisibility(
                visible = inspectPoint != null,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.95f),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(targetScale = 0.95f),
                modifier = Modifier.align(androidx.compose.ui.BiasAlignment(horizontalBias, -1f))
            ) {
                retainedInspectPoint?.let { pt ->
                    val devVal = if (isMetric) pt.deviationCm else pt.deviationInches
                    val devStr = when {
                        abs(devVal) < 0.05f -> "0.0 $devSymbol"
                        devVal > 0f -> "+${"%.1f".format(devVal)} $devSymbol"
                        else -> "${"%.1f".format(devVal)} $devSymbol"
                    }

                    val scopeCorrStr = when (selectedCorrectionUnit) {
                        AngularCorrectionUnit.MOA -> "${"%.1f".format(pt.elevationMOA)} MOA"
                        AngularCorrectionUnit.MIL -> "${"%.1f".format(pt.elevationMIL)} MIL"
                        AngularCorrectionUnit.CLICKS_MOA -> "${(pt.elevationMOA / 0.25f).roundToInt()} clk"
                        AngularCorrectionUnit.CLICKS_MIL -> "${(pt.elevationMIL / 0.10f).roundToInt()} clk"
                    }

                    val velocityStr = if (isMetric) "${pt.remainingVelocityMps.toInt()} m/s" else "${pt.remainingVelocityFps.toInt()} fps"

                    Card(
                        modifier = Modifier.padding(top = 4.dp, start = 8.dp, end = 8.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${pt.distance.toInt()} $distanceSymbol",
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
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = scopeCorrStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = "$velocityStr • ${pt.flightTimeMs.toInt()}ms",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = { inspectPoint = null },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(com.eli.testai.core.common.R.string.cd_ballistics_clear_inspection),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
            }
        }
    }
}