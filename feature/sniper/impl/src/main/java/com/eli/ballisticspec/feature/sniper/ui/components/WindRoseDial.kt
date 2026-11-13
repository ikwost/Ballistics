package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.WindReferenceMode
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import java.util.Locale
import kotlin.math.PI
import com.eli.ballisticspec.feature.sniper.ui.WindClockMath
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive 360° Tactical Wind Rose Dial (Needle-Drag Selector).
 * Touch-drag the wind needle relative to the 12 o'clock bore line.
 * Completely eliminates cramped chips for clean, spacious ergonomics on middle phone screens.
 */
@Composable
fun WindRoseDial(
    windBracket: WindBracket,
    windSpeedUnit: WindSpeedUnit,
    onWindDirectionChanged: (clockHour: Float) -> Unit,
    modifier: Modifier = Modifier,
    onWindSpeedChanged: ((averageMps: Float, gustMps: Float) -> Unit)? = null,
    windReferenceMode: WindReferenceMode = WindReferenceMode.DIRECTION_OF_FIRE,
    isWindDirectionLocked: Boolean = false,
    aerodynamicJumpMil: Float = 0.0f,
    onToggleReferenceMode: () -> Unit = {},
    onToggleWindLock: (Boolean) -> Unit = {}
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val windColor = MaterialTheme.colorScheme.tertiary
    val gustColor = MaterialTheme.colorScheme.error

    val currentClock = WindClockMath.normalizeClockHour(windBracket.directionClockHour)
    val currentAngleDeg = currentClock?.let(WindClockMath::clockToDegrees)

    fun displaySpeed(mps: Float): Float = when (windSpeedUnit) {
        WindSpeedUnit.METERS_PER_SECOND -> mps
        WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.mpsToMph(mps)
        WindSpeedUnit.KNOTS -> UnitConverterUtil.mphToKnots(UnitConverterUtil.mpsToMph(mps))
        WindSpeedUnit.KILOMETERS_PER_HOUR -> UnitConverterUtil.mphToKmh(UnitConverterUtil.mpsToMph(mps))
    }
    val averageDisplay = displaySpeed(windBracket.speedAverageMps)
    val gustDisplay = displaySpeed(windBracket.speedGustMps)
    val windSpeedLabel = String.format(
        Locale.US, "%.1f / %.1f %s", averageDisplay, gustDisplay, windSpeedUnit.symbol
    )

    val clockInt = currentClock?.roundToInt()?.let { if (it <= 0 || it > 12) 12 else it }
    val directionLabel = when (clockInt) {
        null -> "\u2014"
        12 -> stringResource(R.string.sniper_wind_headwind)
        6 -> stringResource(R.string.sniper_wind_tailwind)
        3 -> stringResource(R.string.sniper_wind_crosswind_right_to_left)
        9 -> stringResource(R.string.sniper_wind_crosswind_left_to_right)
        in 1..2, in 4..5 -> stringResource(R.string.sniper_wind_right_oblique_format, clockInt)
        else -> stringResource(R.string.sniper_wind_left_oblique_format, clockInt)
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
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.sniper_wind_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    androidx.compose.material3.FilterChip(
                        selected = windReferenceMode == WindReferenceMode.COMPASS_NORTH,
                        onClick = onToggleReferenceMode,
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = {
                            Text(
                                text = if (windReferenceMode == WindReferenceMode.COMPASS_NORTH) stringResource(R.string.sniper_wind_compass) else stringResource(R.string.sniper_wind_bore),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                    androidx.compose.material3.FilterChip(
                        selected = isWindDirectionLocked,
                        onClick = { onToggleWindLock(!isWindDirectionLocked) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = {
                            Text(
                                text = if (isWindDirectionLocked) stringResource(R.string.sniper_wind_locked) else stringResource(R.string.sniper_wind_free),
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
                            text = stringResource(
                                R.string.sniper_aerodynamic_jump_format,
                                String.format(Locale.US, "%+.2f", aerodynamicJumpMil)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val rotateCwLabel = stringResource(R.string.sniper_wind_rotate_cw_action)
            val rotateCcwLabel = stringResource(R.string.sniper_wind_rotate_ccw_action)

            WindDialLayout(
                dial = {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .testTag("wind_rose_dial")
                        .semantics {
                            contentDescription = "$directionLabel ($windSpeedLabel)"
                            customActions = listOf(
                                CustomAccessibilityAction(rotateCwLabel) {
                                    val nextHour = WindClockMath.normalizeClockHour((currentClock ?: 12f) + 1f) ?: 12f
                                    onWindDirectionChanged(nextHour)
                                    true
                                },
                                CustomAccessibilityAction(rotateCcwLabel) {
                                    val prevHour = WindClockMath.normalizeClockHour((currentClock ?: 12f) - 1f) ?: 12f
                                    onWindDirectionChanged(prevHour)
                                    true
                                }
                            )
                        }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    val center = Offset(size.width / 2f, size.height / 2f)

                                    val initialHour = WindClockMath.clockHourFromPoint(
                                        down.position.x, down.position.y, center.x, center.y
                                    )
                                    initialHour?.let(onWindDirectionChanged)

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull() ?: break
                                        if (!change.pressed) break
                                        change.consume()

                                        val hour = WindClockMath.clockHourFromPoint(
                                            change.position.x, change.position.y, center.x, center.y
                                        )
                                        hour?.let(onWindDirectionChanged)
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val boreArrowPath = remember { Path() }
                    val windArrowPath = remember { Path() }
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
                        boreArrowPath.apply {
                            rewind()
                            moveTo(center.x, center.y - 18.dp.toPx())
                            lineTo(center.x - 6.dp.toPx(), center.y - 6.dp.toPx())
                            lineTo(center.x + 6.dp.toPx(), center.y - 6.dp.toPx())
                            close()
                        }
                        drawPath(boreArrowPath, color = primaryColor)

                        if (currentAngleDeg != null) {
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

                            windArrowPath.apply {
                                rewind()
                                moveTo(endX, endY)
                                lineTo(p1.x, p1.y)
                                lineTo(p2.x, p2.y)
                                close()
                            }
                            drawPath(windArrowPath, color = windColor)

                            // Wind 2 Gust indicator (outer dot)
                            drawCircle(
                                color = gustColor.copy(alpha = 0.85f),
                                radius = 5.dp.toPx(),
                                center = Offset(startX, startY)
                            )
                        }
                    }
                }

                },
                controls = { slotModifier ->
                Column(
                    modifier = slotModifier,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = directionLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Integrated Wind Speed Slider
                    if (onWindSpeedChanged != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val avgSpeedMps = windBracket.speedAverageMps
                        val speedDisplay = stringResource(
                            R.string.sniper_wind_speed_gust_format,
                            String.format(Locale.US, "%.1f", averageDisplay),
                            windSpeedUnit.symbol,
                            String.format(Locale.US, "%.1f", gustDisplay)
                        )

                        Text(
                            text = stringResource(R.string.sniper_wind_speed_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = speedDisplay,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )

                        Slider(
                            value = avgSpeedMps,
                            onValueChange = {
                                onWindSpeedChanged(it, it * 1.4f)
                            },
                            valueRange = 0f..20f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                }
            )
        }
    }
}

@Composable
private fun WindDialLayout(dial: @Composable () -> Unit, controls: @Composable (Modifier) -> Unit) {
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 360.dp * fontScale) {
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                dial()
                controls(Modifier.fillMaxWidth())
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                dial()
                controls(Modifier.weight(1f))
            }
        }
    }
}
