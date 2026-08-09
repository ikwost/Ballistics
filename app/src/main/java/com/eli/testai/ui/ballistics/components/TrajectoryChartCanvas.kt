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
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.R
import com.eli.testai.domain.model.AngularCorrectionUnit
import com.eli.testai.domain.model.BallisticTrajectoryResult
import com.eli.testai.domain.model.DenseTrajectoryPoint
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Modern Jetpack Compose Canvas rendering exterior bullet trajectory.
 * Features dense physical curve interpolation, entry path animation,
 * dynamic Y-axis grid scaling, dual-tone rise/drop gradient shading,
 * Near/Far zero reticles, Apex callouts, and fluid touch crosshair inspection.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrajectoryChartCanvas(
    result: BallisticTrajectoryResult,
    modifier: Modifier = Modifier,
    selectedCorrectionUnit: AngularCorrectionUnit = AngularCorrectionUnit.MOA
) {
    val isMetric = result.params.unitSystem.isMetric
    val distanceSymbol = result.params.unitSystem.distanceUnitSymbol
    val devSymbol = result.params.unitSystem.deviationUnitSymbol

    val primaryColor = MaterialTheme.colorScheme.primary
    val riseColor = Color(0xFF2E7D32) // Tactical Green for Rise
    val dropColor = MaterialTheme.colorScheme.error // Accent Red/Coral for Drop
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f)
    val textLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    val lineOfSightColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    // Dense curve evaluation points starting from X=0 (muzzle)
    val densePoints = result.denseCurvePoints
    if (densePoints.isEmpty()) return

    // Entry path drawing animation
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(result) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(durationMillis = 600))
    }

    // Touch inspection crosshair state (parked until dismissed)
    var inspectPoint by remember { mutableStateOf<DenseTrajectoryPoint?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Chart Header
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.chart_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val maxDistInt = densePoints.lastOrNull()?.distance?.toInt() ?: 300
                Text(
                    text = stringResource(R.string.chart_subtitle_format, distanceSymbol, maxDistInt, distanceSymbol),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }

            // Legend indicators
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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

        Spacer(modifier = Modifier.height(6.dp))

        // Chart Canvas Area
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

                            // Find closest dense point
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

                            inspectPoint = densePoints.minByOrNull { abs(it.distance - targetDist) }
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

                // Deviation values in display unit (cm or in)
                val getDev = { pt: DenseTrajectoryPoint ->
                    if (isMetric) pt.deviationCm else pt.deviationInches
                }

                val maxDev = (densePoints.maxOfOrNull { getDev(it) } ?: 5f).coerceAtLeast(2f)
                val minDev = (densePoints.minOfOrNull { getDev(it) } ?: -20f).coerceAtMost(-5f)

                // Vertical padding so curve utilizes maximum plot space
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

                // 1. Draw Background Grid Lines & Axis Tick Labels
                val yStepCount = 4
                for (i in 0..yStepCount) {
                    val devVal = paddedMinDev + (i * devRange / yStepCount)
                    val yPx = getYPx(devVal)

                    // Grid line
                    drawLine(
                        color = gridColor,
                        start = Offset(paddingLeft, yPx),
                        end = Offset(width - paddingRight, yPx),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Y Label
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

                // Vertical Grid Lines & X Axis Tick Labels (Distance)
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

                // 2. Draw Line of Sight (LOS y = 0) Line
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

                // 3. Build Continuous Physics Curve Path (clamped to animProgress)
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

                    // 4. Dual-Tone Gradient Area Fills
                    // Rise Area Fill (Green above Y=0)
                    val riseFillPath = Path().apply { addPath(densePath) }
                    val lastPt = visibleDensePoints.last()
                    riseFillPath.lineTo(getXPx(lastPt.distance), yZeroPx)
                    riseFillPath.lineTo(getXPx(firstPt.distance), yZeroPx)
                    riseFillPath.close()

                    // Clip Rise fill above yZeroPx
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

                    // Drop Area Fill (Red below Y=0)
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

                    // 5. Draw Curve Stroke Line
                    drawPath(
                        path = densePath,
                        color = primaryColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // 6. Draw Rifle Muzzle Origin Dot at (x=0, y=-sightHeight)
                val muzzleX = getXPx(0f)
                val muzzleY = getYPx(if (isMetric) -result.params.sightHeightCm else -result.params.totalSightHeightInches)
                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = Offset(muzzleX, muzzleY)
                )

                // 7. Draw Crossover Pins & Discrete Table Dots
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

                // Apex Callout Marker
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

                // 8. Parked Touch Inspection Crosshairs
                inspectPoint?.let { pt ->
                    val ix = getXPx(pt.distance)
                    val iy = getYPx(getDev(pt))

                    // Vertical crosshair line
                    drawLine(
                        color = primaryColor.copy(alpha = 0.7f),
                        start = Offset(ix, paddingTop),
                        end = Offset(ix, height - paddingBottom),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    // Horizontal crosshair line
                    drawLine(
                        color = primaryColor.copy(alpha = 0.7f),
                        start = Offset(paddingLeft, iy),
                        end = Offset(width - paddingRight, iy),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    // Highlight target pulse ring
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

            // Parked Crosshair Tooltip Floating Overlay
            inspectPoint?.let { pt ->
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
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 8.dp),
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

                        // Dismiss button
                        IconButton(
                            onClick = { inspectPoint = null },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Inspection",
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
