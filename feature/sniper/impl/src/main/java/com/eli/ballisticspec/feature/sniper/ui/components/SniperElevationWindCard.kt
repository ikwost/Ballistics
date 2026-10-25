package com.eli.ballisticspec.feature.sniper.ui.components

import com.eli.ballisticspec.core.model.EnergyUnit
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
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
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.common.R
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
    val isMilOptic = solution?.isMilOptic ?: true
    val angularUnitLabel = if (isMilOptic) "MIL" else "MOA"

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
                        val elevVal = if (isMilOptic) (solution?.elevationMil ?: 0.0f) else (solution?.elevationMoa ?: 0.0f)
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
                                text = sniperHudText(R.string.sniper_dial_clicks_format, sniperElevationDirection(solution?.dialDirectionElevation ?: "UP"), abs(solution?.dialClicksElevation ?: 0)),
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
                        val windAvg = if (isMilOptic) (solution?.windageMilAvg ?: 0.0f) else (solution?.windageMoaAvg ?: 0.0f)
                        val windGust = if (isMilOptic) (solution?.windageMilGust ?: 0.0f) else (solution?.windageMoaGust ?: 0.0f)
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
                                text = sniperHudText(R.string.sniper_dial_clicks_format, sniperWindDirection(solution?.dialDirectionWindage ?: "R"), abs(solution?.dialClicksWindageAvg ?: 0)),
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
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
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

                        val elevVal = if (isMilOptic) (solution?.elevationMil ?: 0.0f) else (solution?.elevationMoa ?: 0.0f)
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
                                text = sniperHudText(R.string.sniper_dial_clicks_format, sniperElevationDirection(solution?.dialDirectionElevation ?: "UP"), abs(solution?.dialClicksElevation ?: 0)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        val dropText = if (isMetric) {
                            "${"%.1f".format(Locale.US, solution?.linearDropCm ?: 0f)} cm"
                        } else {
                            "${"%.1f".format(Locale.US, solution?.linearDropInches ?: 0f)}\""
                        }
                        val altAngleText = if (isMilOptic) {
                            "${"%.1f".format(Locale.US, solution?.elevationMoa ?: 0f)} MOA"
                        } else {
                            "${"%.2f".format(Locale.US, solution?.elevationMil ?: 0f)} MIL"
                        }
                        Text(
                            text = sniperHudText(R.string.sniper_drop_format, dropText, altAngleText),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier
                            .height(96.dp)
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
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        val windAvg = if (isMilOptic) (solution?.windageMilAvg ?: 0.0f) else (solution?.windageMoaAvg ?: 0.0f)
                        val windGust = if (isMilOptic) (solution?.windageMilGust ?: 0.0f) else (solution?.windageMoaGust ?: 0.0f)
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
                                text = sniperHudText(R.string.sniper_dial_clicks_format, sniperWindDirection(solution?.dialDirectionWindage ?: "R"), abs(solution?.dialClicksWindageAvg ?: 0)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        val clicksWindGust = solution?.dialClicksWindageGust ?: 0
                        val dirWind = solution?.dialDirectionWindage ?: "R"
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
                val apexText = if (isMetric) {
                    "${"%.1f".format(Locale.US, (solution?.maxOrdinateMeters ?: 0f) * 100f)}cm"
                } else {
                    "${"%.1f".format(Locale.US, solution?.maxOrdinateInches ?: 0f)}\""
                }
                val dangerText = if (isMetric) {
                    "${"%.1f".format(Locale.US, solution?.dangerSpaceMeters ?: 0f)}m"
                } else {
                    "${"%.1f".format(Locale.US, solution?.dangerSpaceYards ?: 0f)}y"
                }
                val sgVal = solution?.gyroscopicStabilityFactorSg ?: 0f
                val machVal = solution?.remainingVelocityMach ?: 0f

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
                                Text(
                                    text = sniperHudText(R.string.sniper_flight_time_format, tofText),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = sniperHudText(R.string.sniper_apex_format, apexText),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = sniperHudText(R.string.sniper_velocity_format, velText),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = sniperHudText(R.string.sniper_danger_format, dangerText),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = sniperHudText(R.string.sniper_energy_format, energyText),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val sgColor = if (sgVal >= 1.4f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Sg: ${"%.2f".format(Locale.US, sgVal)} \u2022 M${"%.2f".format(Locale.US, machVal)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = sgColor
                                )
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
                            Text(
                                text = sniperHudText(R.string.sniper_flight_time_format, tofText),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = sniperHudText(R.string.sniper_apex_format, apexText),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        // Column 2: Velocity & Danger Space
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sniperHudText(R.string.sniper_velocity_format, velText),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = sniperHudText(R.string.sniper_danger_format, dangerText),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        // Column 3: Energy & Stability / Mach
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(
                                text = sniperHudText(R.string.sniper_energy_format, energyText),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val sgColor = if (sgVal >= 1.4f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            Text(
                                text = "Sg: ${"%.2f".format(Locale.US, sgVal)} \u2022 M${"%.2f".format(Locale.US, machVal)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = sgColor
                            )
                        }
                    }
                }

                // Drift line (Spin drift, Coriolis, Lead) - Only when active
                if (solution != null && (solution.spinDriftMil > 0.01f || solution.coriolisHorizontalMil != 0f || solution.movingTargetLeadMil > 0.01f)) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (solution.spinDriftMil > 0.01f) {
                            Text(
                                text = sniperHudText(R.string.sniper_spin_format, "%.2f".format(Locale.US, solution.spinDriftMil)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        if (solution.coriolisHorizontalMil != 0f) {
                            Text(
                                text = sniperHudText(R.string.sniper_coriolis_format, "%.2f".format(Locale.US, solution.coriolisHorizontalMil)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        if (solution.movingTargetLeadMil > 0.01f) {
                            Text(
                                text = sniperHudText(R.string.sniper_lead_format, "%.1f".format(Locale.US, solution.movingTargetLeadMil)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
}
