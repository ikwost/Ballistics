package com.eli.testai.feature.sniper.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.model.WindBracket
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 360° Wind Rose Dial (Clock-Face Wind Selector).
 * Allows intuitive touch-dragging of the wind angle relative to the 12 o'clock firing line,
 * displaying both Average Wind 1 and Gust Wind 2.
 */
@Composable
fun WindRoseDial(
    windBracket: WindBracket,
    isMetric: Boolean,
    onWindDirectionChanged: (clockHour: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val windColor = MaterialTheme.colorScheme.tertiary
    val gustColor = MaterialTheme.colorScheme.error

    val currentClock = windBracket.directionClockHour
    val currentAngleDeg = (currentClock * 30.0f) % 360f

    val windSpeedLabel = if (isMetric) {
        "${"%.1f".format(windBracket.speedAverageMps)} / ${"%.1f".format(windBracket.speedGustMps)} m/s"
    } else {
        "${"%.1f".format(windBracket.speedAverageMph)} / ${"%.1f".format(windBracket.speedGustMph)} mph"
    }

    val clockInt = currentClock.roundToInt().let { if (it <= 0 || it > 12) 12 else it }
    val directionLabel = when (clockInt) {
        12 -> "12:00 Headwind"
        6 -> "6:00 Tailwind"
        3 -> "3:00 Full Crosswind (R to L)"
        9 -> "9:00 Full Crosswind (L to R)"
        in 1..2, in 4..5 -> "${clockInt}:00 Right Oblique"
        else -> "${clockInt}:00 Left Oblique"
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "$directionLabel · $windSpeedLabel",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .size(160.dp)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val center = Offset(size.width / 2f, size.height / 2f)

                            val initialDx = down.position.x - center.x
                            val initialDy = down.position.y - center.y
                            val initialAngleRad = atan2(initialDy.toDouble(), initialDx.toDouble())
                            var initialClockAngleDeg = Math.toDegrees(initialAngleRad) + 90.0
                            if (initialClockAngleDeg < 0) initialClockAngleDeg += 360.0
                            val initialHour = (initialClockAngleDeg / 30.0).toFloat().coerceIn(0.1f, 12.0f)
                            onWindDirectionChanged(initialHour)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) break
                                change.consume()

                                val dx = change.position.x - center.x
                                val dy = change.position.y - center.y
                                val angleRad = atan2(dy.toDouble(), dx.toDouble())
                                var clockAngleDeg = Math.toDegrees(angleRad) + 90.0
                                if (clockAngleDeg < 0) clockAngleDeg += 360.0
                                val hour = (clockAngleDeg / 30.0).toFloat().coerceIn(0.1f, 12.0f)
                                onWindDirectionChanged(hour)
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = (size.minDimension / 2f) - 8.dp.toPx()

                // Outer Compass Ring
                drawCircle(
                    color = outlineColor.copy(alpha = 0.4f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Inner Crosshairs
                drawLine(
                    color = outlineColor.copy(alpha = 0.25f),
                    start = Offset(center.x, center.y - radius),
                    end = Offset(center.x, center.y + radius),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = outlineColor.copy(alpha = 0.25f),
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y),
                    strokeWidth = 1.dp.toPx()
                )

                // 12 Clock Ticks
                for (h in 1..12) {
                    val tickAngleRad = (h * 30.0 - 90.0) * (PI / 180.0)
                    val isMajor = (h % 3 == 0)
                    val tickLen = if (isMajor) 10.dp.toPx() else 5.dp.toPx()

                    val outerX = center.x + radius * cos(tickAngleRad).toFloat()
                    val outerY = center.y + radius * sin(tickAngleRad).toFloat()
                    val innerX = center.x + (radius - tickLen) * cos(tickAngleRad).toFloat()
                    val innerY = center.y + (radius - tickLen) * sin(tickAngleRad).toFloat()

                    drawLine(
                        color = if (isMajor) primaryColor else outlineColor,
                        start = Offset(innerX, innerY),
                        end = Offset(outerX, outerY),
                        strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx()
                    )
                }

                // Center Rifle Line of Sight Indicator (12 o'clock arrow)
                val boreArrowPath = Path().apply {
                    moveTo(center.x, center.y - 18.dp.toPx())
                    lineTo(center.x - 6.dp.toPx(), center.y - 6.dp.toPx())
                    lineTo(center.x + 6.dp.toPx(), center.y - 6.dp.toPx())
                    close()
                }
                drawPath(boreArrowPath, color = primaryColor)

                // Draw Wind Vector Arrow pointing inwards from origin clock angle
                val windOriginRad = (currentAngleDeg - 90.0) * (PI / 180.0)
                val startX = center.x + radius * cos(windOriginRad).toFloat()
                val startY = center.y + radius * sin(windOriginRad).toFloat()

                val endX = center.x + (radius * 0.35f) * cos(windOriginRad).toFloat()
                val endY = center.y + (radius * 0.35f) * sin(windOriginRad).toFloat()

                // Wind 1 Average line
                drawLine(
                    color = windColor,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 4.dp.toPx()
                )

                // Arrow head at target inward point
                val arrowHeadRad1 = windOriginRad + PI - 0.35
                val arrowHeadRad2 = windOriginRad + PI + 0.35
                val headLen = 14.dp.toPx()

                val p1 = Offset(
                    endX + headLen * cos(arrowHeadRad1).toFloat(),
                    endY + headLen * sin(arrowHeadRad1).toFloat()
                )
                val p2 = Offset(
                    endX + headLen * cos(arrowHeadRad2).toFloat(),
                    endY + headLen * sin(arrowHeadRad2).toFloat()
                )

                val arrowPath = Path().apply {
                    moveTo(endX, endY)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    close()
                }
                drawPath(arrowPath, color = windColor)

                // Wind 2 Gust indicator (outer dotted arc)
                drawCircle(
                    color = gustColor.copy(alpha = 0.8f),
                    radius = 5.dp.toPx(),
                    center = Offset(startX, startY)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 12 Quick Clock Chips for 1-Tap Tactical Selection
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(12, 1, 2, 3, 4, 5).forEach { hour ->
                val isSelected = clockInt == hour
                FilterChip(
                    selected = isSelected,
                    onClick = { onWindDirectionChanged(hour.toFloat()) },
                    label = { Text("${hour}h", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(6, 7, 8, 9, 10, 11).forEach { hour ->
                val isSelected = clockInt == hour
                FilterChip(
                    selected = isSelected,
                    onClick = { onWindDirectionChanged(hour.toFloat()) },
                    label = { Text("${hour}h", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}
