package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.SniperFiringSolution
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun SniperStandardDopeCardContent(
    solution: SniperFiringSolution,
    isMetric: Boolean,
    energyUnit: EnergyUnit,
    modifier: Modifier = Modifier
) {
    val angularUnit = solution.angularUnit
    val angularUnitLabel = angularUnit.name

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isNarrowScreen = maxWidth < 380.dp

        Column(modifier = Modifier.fillMaxWidth()) {
            // TIER 1: HERO DOPE READOUT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Elevation Column
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = stringResource(R.string.turret_elevation_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    val elevVal = solution.activeElevationAngle
                    val elevSign = stringResource(if (elevVal >= 0f) R.string.sniper_direction_up_short else R.string.sniper_direction_down_short)
                    val elevAbs = abs(elevVal)

                    Row(verticalAlignment = Alignment.Bottom) {
                        val textStyle = if (isNarrowScreen) {
                            MaterialTheme.typography.titleMedium.withTabularDigits()
                        } else {
                            MaterialTheme.typography.headlineSmall.withTabularDigits()
                        }
                        Text(
                            text = "$elevSign ${"%.1f".format(Locale.US, elevAbs)}",
                            style = textStyle,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = angularUnitLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Dial Callout Pill
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = sniperHudText(R.string.sniper_dial_clicks_format, sniperElevationDirection(solution.dialDirectionElevation), abs(solution.dialClicksElevation)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val dropText = if (isMetric) "${"%.1f".format(Locale.US, solution.linearDropCm)} cm" else "${"%.1f".format(Locale.US, solution.linearDropInches)}\""
                    val altAngleText = if (angularUnit == AngularCorrectionUnit.MIL) "${"%.1f".format(Locale.US, solution.elevationMoa)} MOA" else "${"%.2f".format(Locale.US, solution.elevationMil)} MIL"
                    Text(
                        text = sniperHudText(R.string.sniper_drop_format, dropText, altAngleText),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                VerticalDivider(
                    modifier = Modifier.height(96.dp).padding(horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )

                // Windage Column
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = stringResource(R.string.sniper_wind_bracket_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    val windAvg = solution.activeWindageAvgAngle
                    val windGust = if (angularUnit == AngularCorrectionUnit.MIL) solution.windageMilGust else solution.windageMoaGust
                    val windSign = stringResource(if (windAvg >= 0f) R.string.sniper_direction_left_short else R.string.sniper_direction_right_short)
                    val wAvgAbs = abs(windAvg)
                    val wGustAbs = abs(windGust)

                    Row(verticalAlignment = Alignment.Bottom) {
                        val textStyle = if (isNarrowScreen) {
                            MaterialTheme.typography.titleMedium.withTabularDigits()
                        } else {
                            MaterialTheme.typography.headlineSmall.withTabularDigits()
                        }
                        Text(
                            text = "$windSign ${"%.1f".format(Locale.US, wAvgAbs)}-${"%.1f".format(Locale.US, wGustAbs)}",
                            style = textStyle,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = angularUnitLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Wind Dial Callout Pill
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = sniperHudText(R.string.sniper_dial_clicks_format, sniperWindDirection(solution.dialDirectionWindage), abs(solution.dialClicksWindageAvg)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val clicksWindGust = solution.dialClicksWindageGust
                    val dirWind = solution.dialDirectionWindage
                    Text(
                        text = sniperHudText(R.string.sniper_gust_clicks_format, sniperWindDirection(dirWind), abs(clicksWindGust)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            Spacer(modifier = Modifier.height(8.dp))

            // TIER 2: SECONDARY BALLISTICS 3-COLUMN MICRO-GRID
            val tofText = "${"%.2f".format(Locale.US, solution.flightTimeSeconds)}s"
            val velText = if (isMetric) "${solution.remainingVelocityMps.toInt()} m/s" else "${solution.remainingVelocityFps.toInt()} fps"
            val energyValue = when (energyUnit) {
                EnergyUnit.JOULES -> solution.kineticEnergyJoules
                EnergyUnit.FOOT_POUNDS -> solution.kineticEnergyFtLbs
            }
            val energyText = "${energyValue.toInt()} ${energyUnit.symbol}"
            val apexText = if (isMetric) "${"%.1f".format(Locale.US, solution.maxOrdinateMeters * 100f)}cm" else "${"%.1f".format(Locale.US, solution.maxOrdinateInches)}\""
            val dangerText = if (isMetric) "${"%.1f".format(Locale.US, solution.dangerSpaceMeters)}m" else "${"%.1f".format(Locale.US, solution.dangerSpaceYards)}y"
            val sgVal = solution.gyroscopicStabilityFactorSg
            val machVal = solution.remainingVelocityMach

            val expandedFontScale = LocalDensity.current.fontScale
            if (expandedFontScale >= 1.3f) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = sniperHudText(R.string.sniper_flight_time_format, tofText), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = sniperHudText(R.string.sniper_apex_format, apexText), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = sniperHudText(R.string.sniper_velocity_format, velText), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = sniperHudText(R.string.sniper_danger_format, dangerText), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = sniperHudText(R.string.sniper_energy_format, energyText), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val sgColor = if (sgVal >= 1.4f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        Column(horizontalAlignment = Alignment.End) {
                            Text(text = stringResource(R.string.sniper_stability_mach_format, sgVal, machVal), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = sgColor)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Column 1: Time & Apex
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = sniperHudText(R.string.sniper_flight_time_format, tofText), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = sniperHudText(R.string.sniper_apex_format, apexText), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }

                    // Column 2: Velocity & Danger Space
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = sniperHudText(R.string.sniper_velocity_format, velText), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = sniperHudText(R.string.sniper_danger_format, dangerText), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }

                    // Column 3: Energy & Stability / Mach
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(text = sniperHudText(R.string.sniper_energy_format, energyText), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        val sgColor = if (sgVal >= 1.4f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        Text(text = stringResource(R.string.sniper_stability_mach_format, sgVal, machVal), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = sgColor)
                    }
                }
            }

            // Drift line (Spin drift, Coriolis, Lead) - Only when active
            if (solution.spinDriftMil > 0.01f || solution.coriolisHorizontalMil != 0f || solution.movingTargetLeadMil > 0.01f) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (solution.spinDriftMil > 0.01f) {
                        Text(text = sniperHudText(R.string.sniper_spin_format, "%.2f".format(Locale.US, solution.spinDriftMil)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    if (solution.coriolisHorizontalMil != 0f) {
                        Text(text = sniperHudText(R.string.sniper_coriolis_format, "%.2f".format(Locale.US, solution.coriolisHorizontalMil)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    if (solution.movingTargetLeadMil > 0.01f) {
                        Text(text = sniperHudText(R.string.sniper_lead_format, "%.1f".format(Locale.US, solution.movingTargetLeadMil)), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}
