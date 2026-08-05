package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.domain.model.BallisticTrajectoryResult

/**
 * Jetpack Compose Canvas rendering the real-time visual bullet trajectory curve,
 * zero crossover points, and max ordinate apex.
 */
@Composable
fun TrajectoryChartCanvas(
    result: BallisticTrajectoryResult,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val riseColor = Color(0xFF2E7D32) // Dark Green
    val dropColor = MaterialTheme.colorScheme.error
    val lineOfSightColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)

    val points = result.points
    if (points.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .padding(16.dp)
    ) {
        Text(
            text = "Bullet Trajectory Curve (Relative to Line of Sight)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val width = size.width
                val height = size.height

                val paddingX = 24.dp.toPx()
                val paddingY = 20.dp.toPx()

                val drawWidth = width - (paddingX * 2)
                val drawHeight = height - (paddingY * 2)

                val maxDist = (points.maxOfOrNull { it.distance } ?: 300f).coerceAtLeast(10f)

                // Deviations in cm for y-scale
                val maxDev = (points.maxOfOrNull { it.deviationCm } ?: 5f).coerceAtLeast(2f)
                val minDev = (points.minOfOrNull { it.deviationCm } ?: -20f).coerceAtMost(-5f)

                val devRange = (maxDev - minDev).coerceAtLeast(10f)

                val getXPx = { dist: Float ->
                    paddingX + (dist / maxDist) * drawWidth
                }

                val getYPx = { devCm: Float ->
                    // High values (rise) map to top of canvas, negative values (drop) map to bottom
                    val norm = (devCm - minDev) / devRange
                    paddingY + (1f - norm) * drawHeight
                }

                val yZeroPx = getYPx(0f)

                // 1. Draw Line of Sight (y = 0)
                drawLine(
                    color = lineOfSightColor,
                    start = Offset(paddingX, yZeroPx),
                    end = Offset(width - paddingX, yZeroPx),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )

                // 2. Draw Trajectory Curve Path
                val curvePath = Path()
                val firstPoint = points.first()
                curvePath.moveTo(getXPx(firstPoint.distance), getYPx(firstPoint.deviationCm))

                for (i in 1 until points.size) {
                    val pt = points[i]
                    val prevPt = points[i - 1]

                    val x1 = getXPx(prevPt.distance)
                    val y1 = getYPx(prevPt.deviationCm)
                    val x2 = getXPx(pt.distance)
                    val y2 = getYPx(pt.deviationCm)

                    val controlX = (x1 + x2) / 2f
                    curvePath.cubicTo(controlX, y1, controlX, y2, x2, y2)
                }

                drawPath(
                    path = curvePath,
                    color = primaryColor,
                    style = Stroke(width = 3.dp.toPx())
                )

                // 3. Draw Points & Markers
                for (pt in points) {
                    val px = getXPx(pt.distance)
                    val py = getYPx(pt.deviationCm)

                    val dotColor = when {
                        pt.isZeroDistance -> primaryColor
                        pt.deviationCm >= 0f -> riseColor
                        else -> dropColor
                    }

                    val radius = if (pt.isZeroDistance) 7.dp.toPx() else 4.dp.toPx()

                    drawCircle(
                        color = dotColor,
                        radius = radius,
                        center = Offset(px, py)
                    )

                    if (pt.isZeroDistance) {
                        drawCircle(
                            color = Color.White,
                            radius = 3.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }
    }
}
