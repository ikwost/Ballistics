package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.WindBracket
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 360Â° Tactical Wind Rose Dial (Needle-Drag Selector).
 * Touch-drag the wind needle relative to the 12 o'clock bore line.
 * Completely eliminates cramped chips for clean, spacious ergonomics on middle phone screens.
 */
@Composable
fun WindRoseDial(
    windBracket: WindBracket,
    isMetric: Boolean,
    onWindDirectionChanged: (clockHour: Float) -> Unit,
    modifier: Modifier = Modifier,
    onWindSpeedChanged: ((averageMps: Float, gustMps: Float) -> Unit)? = null,
    windReferenceMode: com.eli.ballisticspec.feature.sniper.ui.WindReferenceMode = com.eli.ballisticspec.feature.sniper.ui.WindReferenceMode.DIRECTION_OF_FIRE,
    isWindDirectionLocked: Boolean = false,
    aerodynamicJumpMil: Float = 0.0f,
    onToggleReferenceMode: () -> Unit = {},
    onToggleWindLock: (Boolean) -> Unit = {}
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val windColor = MaterialTheme.colorScheme.tertiary
    val gustColor = MaterialTheme.colorScheme.error

    val currentClock = windBracket.directionClockHour
    val currentAngleDeg = (currentClock * 30.0f) % 360f

    val windSpeedLabel = if (isMetric) {
        String.format(Locale.US, "%.1f / %.1f m/s", windBracket.speedAverageMps, windBracket.speedGustMps)
    } else {
        String.format(Locale.US, "%.1f / %.1f mph", windBracket.speedAverageMph, windBracket.speedGustMph)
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "WIND",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    androidx.compose.material3.FilterChip(
                        selected = windReferenceMode == com.eli.ballisticspec.feature.sniper.ui.WindReferenceMode.COMPASS_NORTH,
                        onClick = onToggleReferenceMode,
                        label = {
                            Text(
                                text = if (windReferenceMode == com.eli.ballisticspec.feature.sniper.ui.WindReferenceMode.COMPASS_NORTH) "COMPASS" else "BORE",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    androidx.compose.material3.FilterChip(
                        selected = isWindDirectionLocked,
                        onClick = { onToggleWindLock(!isWindDirectionLocked) },
                        label = {
                            Text(
                                text = if (isWindDirectionLocked) "LOCKED" else "FREE",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = windSpeedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (kotlin.math.abs(aerodynamicJumpMil) > 0.005f) {
                        Text(
                            text = String.format(Locale.US, "AJ: %+.2f MIL", aerodynamicJumpMil),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = directionLabel,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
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

                    // Wind 2 Gust indicator (outer dot)
                    drawCircle(
                        color = gustColor.copy(alpha = 0.85f),
                        radius = 5.dp.toPx(),
                        center = Offset(startX, startY)
                    )
                }
            }

            // Integrated Wind Speed Slider
            if (onWindSpeedChanged != null) {
                Spacer(modifier = Modifier.height(8.dp))
                val avgSpeedMps = windBracket.speedAverageMps
                val speedDisplay = if (isMetric) {
                    String.format(Locale.US, "%.1f m/s (Gust: %.1f)", avgSpeedMps, avgSpeedMps * 1.5f)
                } else {
                    String.format(Locale.US, "%.1f mph (Gust: %.1f)", windBracket.speedAverageMph, windBracket.speedGustMph)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Speed (Avg / Gust)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = speedDisplay,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Slider(
                    value = avgSpeedMps,
                    onValueChange = {
                        onWindSpeedChanged(it, it * 1.5f)
                    },
                    valueRange = 0f..20f,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
