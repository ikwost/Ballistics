package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.R
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import java.util.Locale

@Composable
fun BallisticStatsCard(
    calibration: TargetCalibration,
    activeGroup: ShotGroup?,
    result: ShotGroupResult?,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = CardDefaults.outlinedCardBorder(enabled = true),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                val groupTitle = activeGroup?.let { "BALLISTIC PRO [Group ${it.name}]" } ?: "BALLISTIC PRO"
                Text(
                    text = groupTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = activeGroup?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${calibration.caliber.displayName} @ ${calibration.distanceValue.toInt()} ${calibration.distanceUnit.symbol}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Optional Metadata Tag Bar
            val meta = calibration.metadata
            if (meta.rifleName.isNotBlank() || meta.bulletGrain.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    if (meta.rifleName.isNotBlank()) {
                        Text(
                            text = "Rifle: ${meta.rifleName}  ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (meta.bulletGrain.isNotBlank()) {
                        Text(
                            text = "Load: ${meta.bulletGrain}  ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (meta.velocityFps.isNotBlank()) {
                        Text(
                            text = "Vel: ${meta.velocityFps}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (result != null) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_group_size),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val spreadText = if (calibration.unit == MeasurementUnit.INCHES) {
                            stringResource(R.string.format_inches_val, result.extremeSpreadInches)
                        } else {
                            stringResource(R.string.format_cm_val, result.extremeSpreadCm)
                        }
                        Text(
                            text = spreadText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_angular_moa),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.format_moa_val, result.extremeSpreadMOA),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_angular_mil),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.format_mil_val, result.extremeSpreadMIL),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (result.expectedTrajectoryOffsetInches != 0f) {
                    val trajText = if (calibration.unit == MeasurementUnit.INCHES) {
                        String.format(Locale.US, "Expected Trajectory @ %d%s (%d%s Zero): %.2f in", 
                            calibration.distanceValue.toInt(), calibration.distanceUnit.symbol,
                            calibration.zeroDistanceValue.toInt(), calibration.distanceUnit.symbol,
                            result.expectedTrajectoryOffsetInches)
                    } else {
                        String.format(Locale.US, "Expected Trajectory @ %d%s (%d%s Zero): %.1f cm", 
                            calibration.distanceValue.toInt(), calibration.distanceUnit.symbol,
                            calibration.zeroDistanceValue.toInt(), calibration.distanceUnit.symbol,
                            result.expectedTrajectoryOffsetCm)
                    }
                    Text(
                        text = trajText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_shots_count, result.shotCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(16.dp))

                    val elevDir = if (result.elevationClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down)
                    val windDir = if (result.windageClicks >= 0) stringResource(R.string.direction_right) else stringResource(R.string.direction_left)
                    val frontClicks = result.frontSightElevationClicks
                    val scopeText = if (activeGroup?.aimPoint != null) {
                        if (frontClicks != null) {
                            val frontDir = if (frontClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down)
                            "Front Post: $frontDir ${kotlin.math.abs(frontClicks)} clk (1.25 MOA) | Rear Windage: $windDir ${kotlin.math.abs(result.windageClicks)} clk (${calibration.turretIncrement.displayName})"
                        } else {
                            stringResource(
                                R.string.scope_adjustment_format,
                                calibration.turretIncrement.displayName,
                                kotlin.math.abs(result.elevationClicks),
                                elevDir,
                                kotlin.math.abs(result.windageClicks),
                                windDir
                            )
                        }
                    } else {
                        stringResource(R.string.scope_adjustment_prompt)
                    }

                    Text(
                        text = scopeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (activeGroup?.aimPoint != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.empty_impacts_prompt),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
