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
import androidx.compose.foundation.shape.CircleShape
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
import com.eli.ballisticspec.core.model.VerticalDirection
import java.util.Locale
import kotlin.math.abs

/**
 * Tactical High-Contrast Elevation and Wind DOPE Card.
 * 2-Tier Material 3 design:
 * - Tier 1: Hero Elevation & Windage numbers with prominent dial callout pill badges.
 * - Tier 2: Clean 3-column micro-grid for secondary ballistic metrics.
 * - Optional FIRE/TOF trigger button for immediate flight countdown and haptic feedback.
 */
@Composable
fun SniperElevationWindCard(
    solution: SniperFiringSolution?,
    isMetric: Boolean,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    onTriggerFire: (() -> Unit)? = null,
    isSimulatingShot: Boolean = false,
    energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS
) {
    if (solution == null) {
        BallisticSpecCard(modifier = modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.sniper_solution_unavailable),
                modifier = Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val angularUnit = solution?.angularUnit ?: AngularCorrectionUnit.MIL
    val angularUnitLabel = angularUnit.name

    if (isCompact) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // TIER 1: HERO DOPE READOUT
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Elevation Column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = stringResource(R.string.turret_elevation_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val elevVal = solution?.activeElevationAngle ?: 0.0f
                        val elevSign = stringResource(if (elevVal >= 0f) R.string.sniper_direction_up_short else R.string.sniper_direction_down_short)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$elevSign ${"%.1f".format(Locale.US, abs(elevVal))}",
                                style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                                softWrap = false,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = angularUnitLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = sniperHudText(R.string.sniper_dial_clicks_format, sniperElevationDirection(solution?.dialDirectionElevation ?: VerticalDirection.UP), abs(solution?.dialClicksElevation ?: 0)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    VerticalDivider(
                        modifier = Modifier
                            .height(56.dp)
                            .padding(horizontal = 8.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )

                    // Windage Column
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = stringResource(R.string.sniper_wind_bracket_title),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        val windAvg = solution?.activeWindageAvgAngle ?: 0.0f
                        val windGust = if (angularUnit == AngularCorrectionUnit.MIL) (solution?.windageMilGust ?: 0.0f) else (solution?.windageMoaGust ?: 0.0f)
                        val windSign = stringResource(if (windAvg >= 0f) R.string.sniper_direction_left_short else R.string.sniper_direction_right_short)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$windSign ${"%.1f".format(Locale.US, abs(windAvg))}-${"%.1f".format(Locale.US, abs(windGust))}",
                                style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                                softWrap = false,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = angularUnitLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = sniperHudText(R.string.sniper_dial_clicks_format, sniperWindDirection(solution?.dialDirectionWindage ?: HorizontalDirection.RIGHT), abs(solution?.dialClicksWindageAvg ?: 0)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                // Compact secondary ballistic metrics
                val tofText = "${"%.2f".format(Locale.US, solution?.flightTimeSeconds ?: 0f)}s"
                val velText = if (isMetric) {
                    "${(solution?.remainingVelocityMps ?: 0f).toInt()} m/s"
                } else {
                    "${(solution?.remainingVelocityFps ?: 0f).toInt()} fps"
                }
                val energyValue = when (energyUnit) {
                    EnergyUnit.JOULES -> solution.kineticEnergyJoules
                    EnergyUnit.FOOT_POUNDS -> solution.kineticEnergyFtLbs
                }
                val energyText = "${energyValue.toInt()} ${energyUnit.symbol}"

                val compactFontScale = LocalDensity.current.fontScale
                Spacer(modifier = Modifier.height(4.dp))
                if (compactFontScale >= 1.3f) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = sniperHudText(R.string.sniper_flight_time_format, tofText),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = sniperHudText(R.string.sniper_velocity_format, velText),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = sniperHudText(R.string.sniper_energy_format, energyText),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = sniperHudText(R.string.sniper_flight_time_format, tofText),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = sniperHudText(R.string.sniper_velocity_format, velText),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = sniperHudText(R.string.sniper_energy_format, energyText),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    } else {
        BallisticSpecCard(
            modifier = modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            SniperStandardDopeCardContent(
                solution = solution,
                isMetric = isMetric,
                energyUnit = energyUnit
            )
        }
    }
}
