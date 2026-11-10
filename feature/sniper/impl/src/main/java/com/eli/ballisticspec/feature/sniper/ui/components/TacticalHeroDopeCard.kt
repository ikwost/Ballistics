package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.HorizontalDirection
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.TransonicState
import com.eli.ballisticspec.core.model.VerticalDirection
import java.util.Locale
import kotlin.math.abs

/** Readable signed holds. Hold direction and turret dialing intentionally use separate conventions. */
@Composable
fun TacticalHeroDopeCard(
    solution: SniperFiringSolution?,
    isMetric: Boolean,
    modifier: Modifier = Modifier,
    energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS
) {
    val unit = solution?.angularUnit?.name ?: "MIL"
    val elevation = solution?.activeElevationAngle ?: 0f
    val wind = solution?.activeWindageAvgAngle ?: 0f
    val elevationDirection = when {
        solution == null -> ""
        elevation > 0f -> stringResource(R.string.sniper_direction_up_short)
        elevation < 0f -> stringResource(R.string.sniper_direction_down_short)
        else -> ""
    }
    val windDirection = when {
        solution == null -> ""
        wind > 0f -> stringResource(R.string.sniper_direction_left_short)
        wind < 0f -> stringResource(R.string.sniper_direction_right_short)
        else -> ""
    }
    val isSolved = solution != null
    val valueAlpha = if (isSolved) 1f else 0.45f

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Primary DOPE Row: Side-by-side Elevation and Wind Bracket
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Elevation Column
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.turret_elevation_title),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val elevHoldText = if (isSolved) {
                        sniperHudText(R.string.sniper_turret_hold_format, elevationDirection,
                            "${"%.1f".format(Locale.US, abs(elevation))} $unit")
                    } else {
                        "Hold: --.- $unit"
                    }
                    Text(
                        text = elevHoldText,
                        style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = valueAlpha)
                    )
                    val elevDialText = if (isSolved) {
                        sniperHudText(R.string.sniper_dial_clicks_format,
                            sniperElevationDirection(solution.dialDirectionElevation), abs(solution.dialClicksElevation))
                    } else {
                        "DIAL: -- clk"
                    }
                    Text(
                        text = elevDialText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha)
                    )
                }

                // Wind Bracket Column
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sniper_wind_bracket_title),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    val windHoldText = if (isSolved) {
                        sniperHudText(R.string.sniper_turret_hold_format, windDirection,
                            "${"%.1f".format(Locale.US, abs(wind))} $unit")
                    } else {
                        "Hold: --.- $unit"
                    }
                    Text(
                        text = windHoldText,
                        style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = valueAlpha)
                    )
                    val windDialText = if (isSolved) {
                        sniperHudText(R.string.sniper_dial_clicks_format,
                            sniperWindDirection(solution.dialDirectionWindage), abs(solution.dialClicksWindageAvg))
                    } else {
                        "DIAL: -- clk"
                    }
                    Text(
                        text = windDialText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha)
                    )
                    if (isSolved && abs(solution.dialClicksWindageGust) > 0) {
                        Text(
                            text = sniperHudText(R.string.sniper_gust_clicks_format,
                                when {
                                    solution.dialClicksWindageGust > 0 -> sniperWindDirection(HorizontalDirection.RIGHT)
                                    solution.dialClicksWindageGust < 0 -> sniperWindDirection(HorizontalDirection.LEFT)
                                    else -> ""
                                }, abs(solution.dialClicksWindageGust)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                thickness = 0.5.dp
            )

            // Secondary Metrics Row: TOF | Velocity | Energy | Drop | Mach
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val tofText = if (isSolved) {
                    sniperHudText(R.string.sniper_flight_time_format, "${"%.2f".format(Locale.US, solution.flightTimeSeconds)}s")
                } else "TOF: -.--s"
                Text(tofText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha))

                val velText = if (isSolved) {
                    val vel = if (isMetric) "${solution.remainingVelocityMps.toInt()} m/s" else "${solution.remainingVelocityFps.toInt()} fps"
                    sniperHudText(R.string.sniper_velocity_format, vel)
                } else "VEL: ---"
                Text(velText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha))

                val energyText = if (isSolved) {
                    val energy = if (energyUnit == EnergyUnit.JOULES) solution.kineticEnergyJoules else solution.kineticEnergyFtLbs
                    sniperHudText(R.string.sniper_energy_format, "${energy.toInt()} ${energyUnit.symbol}")
                } else "ENG: ---"
                Text(energyText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha))

                val dropText = if (isSolved) {
                    val metricDrop = "${solution.linearDropCm.toInt()} cm"
                    val imperialDrop = "${solution.linearDropInches.toInt()} in"
                    sniperHudText(R.string.sniper_drop_format,
                        if (isMetric) metricDrop else imperialDrop, if (isMetric) imperialDrop else metricDrop)
                } else "Drop: ---"
                Text(dropText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha))

                val machFormatted = if (solution != null) "%.2f".format(Locale.US, solution.remainingVelocityMach) else "-.--"
                val machText = "M$machFormatted"
                Text(machText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha))
            }
        }
    }
}
