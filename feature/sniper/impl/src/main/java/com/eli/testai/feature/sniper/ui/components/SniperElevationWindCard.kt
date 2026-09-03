package com.eli.testai.feature.sniper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.core.model.SniperFiringSolution

/**
 * Tactical High-Contrast Elevation and Wind Card.
 * Displays massive typography for quick firing solutions under stress,
 * clearly distinguishing between physical Turret Dial Clicks and Reticle Holdover values.
 */
@Composable
fun SniperElevationWindCard(
    solution: SniperFiringSolution?,
    isMetric: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            val isMilOptic = solution?.isMilOptic ?: true
            val angularUnitLabel = if (isMilOptic) "MIL" else "MOA"

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Elevation Section
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ELEVATION",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val elevVal = if (isMilOptic) (solution?.elevationMil ?: 0.0f) else (solution?.elevationMoa ?: 0.0f)
                    val elevSign = if (elevVal >= 0f) "▲" else "▼"
                    val elevAbs = kotlin.math.abs(elevVal)

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$elevSign ${"%.1f".format(elevAbs)}",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = angularUnitLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Promoted Dial Box
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = solution?.dialElevationCallout ?: "DIAL: UP 0 clk",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val dropText = if (isMetric) {
                        "${"%.1f".format(solution?.linearDropCm ?: 0f)} cm"
                    } else {
                        "${"%.1f".format(solution?.linearDropInches ?: 0f)}\""
                    }
                    val altAngleText = if (isMilOptic) {
                        "${"%.1f".format(solution?.elevationMoa ?: 0f)} MOA"
                    } else {
                        "${"%.2f".format(solution?.elevationMil ?: 0f)} MIL"
                    }
                    Text(
                        text = "Drop: $dropText ($altAngleText)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                // Vertical Divider
                androidx.compose.material3.VerticalDivider(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                // Windage Section
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WIND BRACKET",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val windAvg = if (isMilOptic) (solution?.windageMilAvg ?: 0.0f) else (solution?.windageMoaAvg ?: 0.0f)
                    val windGust = if (isMilOptic) (solution?.windageMilGust ?: 0.0f) else (solution?.windageMoaGust ?: 0.0f)
                    val windSign = if (windAvg >= 0f) "◄" else "►"
                    val wAvgAbs = kotlin.math.abs(windAvg)
                    val wGustAbs = kotlin.math.abs(windGust)

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$windSign ${"%.1f".format(wAvgAbs)}-${"%.1f".format(wGustAbs)}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = angularUnitLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Promoted Dial Box for Windage
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = solution?.dialWindageCallout ?: "DIAL: R 0 clk",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val clicksWindGust = solution?.dialClicksWindageGust ?: 0
                    val dirWind = solution?.dialDirectionWindage ?: "R"
                    Text(
                        text = "Gust: $dirWind ${kotlin.math.abs(clicksWindGust)} clk",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(8.dp))

            // Flight Metrics Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val tof = "%.2fs".format(solution?.flightTimeSeconds ?: 0f)
                val vel = if (isMetric) {
                    "${(solution?.remainingVelocityMps ?: 0f).toInt()} m/s"
                } else {
                    "${(solution?.remainingVelocityFps ?: 0f).toInt()} fps"
                }
                val energy = if (isMetric) {
                    "${(solution?.kineticEnergyJoules ?: 0f).toInt()} J"
                } else {
                    "${(solution?.kineticEnergyFtLbs ?: 0f).toInt()} ft-lbs"
                }

                Text(
                    text = "TOF: $tof",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "VEL: $vel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "ENERGY: $energy",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (solution != null && (solution.spinDriftMil > 0f || solution.movingTargetLeadMil > 0f || solution.coriolisHorizontalMil != 0f)) {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val sdText = "Spin: ${"%.2f".format(solution.spinDriftMil)} MIL"
                    val corText = "Cor: ${"%.2f".format(solution.coriolisHorizontalMil)} MIL"
                    val sgText = "Sg: ${"%.2f".format(solution.gyroscopicStabilityFactorSg)}"

                    Text(
                        text = sdText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Text(
                        text = corText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    if (solution.movingTargetLeadMil > 0.01f) {
                        Text(
                            text = "Lead: ${"%.1f".format(solution.movingTargetLeadMil)} MIL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = sgText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (solution.gyroscopicStabilityFactorSg >= 1.4f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }

            if (solution != null && (solution.maxOrdinateMeters > 0f || solution.dangerSpaceMeters > 0f)) {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val maxOrdText = if (isMetric) {
                        "Apex: ${"%.1f".format(solution.maxOrdinateMeters * 100f)} cm @ ${solution.apexDistanceMeters.toInt()}m"
                    } else {
                        "Apex: ${"%.1f".format(solution.maxOrdinateInches)}\" @ ${solution.apexDistanceYards.toInt()}y"
                    }

                    val dangerText = if (isMetric) {
                        "Danger: ${"%.1f".format(solution.dangerSpaceMeters)}m"
                    } else {
                        "Danger: ${"%.1f".format(solution.dangerSpaceYards)}y"
                    }

                    val angleFallText = "Fall: ${"%.1f".format(solution.angleFallDegrees)}°"

                    Text(
                        text = maxOrdText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = dangerText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = angleFallText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}
