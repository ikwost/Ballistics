package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.eli.ballisticspec.core.model.isMoaFamily
import java.util.Locale
import kotlin.math.abs

/** Readable signed holds. Hold direction and turret dialing intentionally use separate conventions. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TacticalHeroDopeCard(
    solution: SniperFiringSolution?,
    isMetric: Boolean,
    modifier: Modifier = Modifier,
    energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS,
    dialedElevationMil: Float = 0f,
    dialedWindageMil: Float = 0f
) {
    val unit = solution?.angularUnit?.name ?: "MIL"
    val isSolved = solution != null
    val isMoa = solution?.angularUnit?.isMoaFamily == true
    val isElevDialed = abs(dialedElevationMil) > 0.05f
    val isWindDialed = abs(dialedWindageMil) > 0.05f
    val rawElevation = solution?.activeElevationAngle ?: 0f
    val rawWind = solution?.activeWindageAvgAngle ?: 0f
    val elevation = when {
        solution == null -> 0f
        !isElevDialed -> rawElevation
        abs(solution.elevationMil - dialedElevationMil) <= 0.05f -> 0f
        else -> {
            val deltaMil = solution.elevationMil - dialedElevationMil
            if (isMoa) deltaMil * 3.43775f else deltaMil
        }
    }
    val wind = when {
        solution == null -> 0f
        !isWindDialed -> rawWind
        abs(solution.windageMilAvg - dialedWindageMil) <= 0.05f -> 0f
        else -> {
            val deltaMil = solution.windageMilAvg - dialedWindageMil
            if (isMoa) deltaMil * 3.43775f else deltaMil
        }
    }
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
    val valueAlpha = if (isSolved) 1f else 0.45f

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val elevationContent: @Composable (Modifier) -> Unit = { slotModifier ->
                Column(modifier = slotModifier) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.turret_elevation_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (isSolved && isElevDialed) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.sniper_turret_dialed),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    val elevHoldText = if (isSolved) {
                        sniperHudText(
                            R.string.sniper_turret_hold_format,
                            elevationDirection,
                            "${"%.1f".format(Locale.US, abs(elevation))} $unit"
                        )
                    } else {
                        sniperHudText(R.string.sniper_turret_hold_placeholder, unit)
                    }
                    Text(
                        text = elevHoldText,
                        style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = valueAlpha)
                    )
                    val elevDialText = if (isSolved) {
                        sniperHudText(
                            R.string.sniper_dial_clicks_format,
                            sniperElevationDirection(solution.dialDirectionElevation),
                            abs(solution.dialClicksElevation)
                        )
                    } else {
                        stringResource(R.string.sniper_dial_clicks_placeholder)
                    }
                    Text(
                        text = elevDialText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha)
                    )
                }
            }

            val windContent: @Composable (Modifier) -> Unit = { slotModifier ->
                Column(modifier = slotModifier) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.sniper_wind_bracket_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (isSolved && isWindDialed) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.sniper_turret_dialed),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    val windHoldText = if (isSolved) {
                        sniperHudText(
                            R.string.sniper_turret_hold_format,
                            windDirection,
                            "${"%.1f".format(Locale.US, abs(wind))} $unit"
                        )
                    } else {
                        sniperHudText(R.string.sniper_turret_hold_placeholder, unit)
                    }
                    Text(
                        text = windHoldText,
                        style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = valueAlpha)
                    )
                    val windDialText = if (isSolved) {
                        sniperHudText(
                            R.string.sniper_dial_clicks_format,
                            sniperWindDirection(solution.dialDirectionWindage),
                            abs(solution.dialClicksWindageAvg)
                        )
                    } else {
                        stringResource(R.string.sniper_dial_clicks_placeholder)
                    }
                    Text(
                        text = windDialText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha)
                    )
                    if (isSolved && abs(solution.dialClicksWindageGust) > 0) {
                        Text(
                            text = sniperHudText(
                                R.string.sniper_gust_clicks_format,
                                when {
                                    solution.dialClicksWindageGust > 0 -> sniperWindDirection(HorizontalDirection.RIGHT)
                                    solution.dialClicksWindageGust < 0 -> sniperWindDirection(HorizontalDirection.LEFT)
                                    else -> ""
                                },
                                abs(solution.dialClicksWindageGust)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // Primary DOPE Section: Side-by-side when spacious, stacked cleanly at narrow / large-font scales
            val fontScale = LocalDensity.current.fontScale
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth < 300.dp || fontScale >= 1.5f) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        elevationContent(Modifier.fillMaxWidth())
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            thickness = 0.5.dp
                        )
                        windContent(Modifier.fillMaxWidth())
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        elevationContent(Modifier.weight(1f))
                        windContent(Modifier.weight(1f))
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                thickness = 0.5.dp
            )

            // Secondary Metrics Row: TOF | Velocity | Energy | Drop | Mach
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val tofText = if (isSolved) {
                    sniperHudText(R.string.sniper_flight_time_format, "${"%.2f".format(Locale.US, solution.flightTimeSeconds)}s")
                } else {
                    sniperHudText(R.string.sniper_flight_time_format, "-.--s")
                }
                Text(tofText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha))

                val velText = if (isSolved) {
                    val vel = if (isMetric) "${solution.remainingVelocityMps.toInt()} m/s" else "${solution.remainingVelocityFps.toInt()} fps"
                    sniperHudText(R.string.sniper_velocity_format, vel)
                } else {
                    sniperHudText(R.string.sniper_velocity_format, "---")
                }
                Text(velText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha))

                val energyText = if (isSolved) {
                    val energy = if (energyUnit == EnergyUnit.JOULES) solution.kineticEnergyJoules else solution.kineticEnergyFtLbs
                    sniperHudText(R.string.sniper_energy_format, "${energy.toInt()} ${energyUnit.symbol}")
                } else {
                    sniperHudText(R.string.sniper_energy_format, "---")
                }
                Text(energyText, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = valueAlpha))

                val dropText = if (isSolved) {
                    val metricDrop = "${solution.linearDropCm.toInt()} cm"
                    val imperialDrop = "${solution.linearDropInches.toInt()} in"
                    sniperHudText(R.string.sniper_drop_format,
                        if (isMetric) metricDrop else imperialDrop, if (isMetric) imperialDrop else metricDrop)
                } else {
                    sniperHudText(R.string.sniper_drop_format, "---", "---")
                }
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
