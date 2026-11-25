package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticAnimatedCounter
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalNightVisionActive
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import java.util.Locale

@Composable
internal fun GroupDispersionMetricsGrid(
    result: ShotGroupResult,
    unit: MeasurementUnit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Extreme Spread (ES)
        Column {
            Text(
                text = stringResource(R.string.label_group_size),
                style = com.eli.ballisticspec.core.designsystem.ui.theme.CompactMetricLabelStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val spreadText = if (result.shotCount == 1) {
                stringResource(R.string.one_shot_zero)
            } else if (unit == MeasurementUnit.INCHES) {
                stringResource(R.string.format_inches_val, result.extremeSpreadInches)
            } else {
                stringResource(R.string.format_cm_val, result.extremeSpreadCm)
            }
            BallisticAnimatedCounter(
                value = spreadText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Mean Radius (MR)
        if (result.meanRadiusInches > 0.001f) {
            Column {
                Text(
                    text = stringResource(R.string.label_mean_radius),
                    style = com.eli.ballisticspec.core.designsystem.ui.theme.CompactMetricLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val mrText = if (unit == MeasurementUnit.INCHES) {
                    String.format(Locale.US, "%.3f in", result.meanRadiusInches)
                } else {
                    String.format(Locale.US, "%.2f cm", result.meanRadiusCm)
                }
                BallisticAnimatedCounter(
                    value = mrText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Angular Dispersion (MOA & Sub-MOA Badge)
        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.label_angular_moa),
                    style = com.eli.ballisticspec.core.designsystem.ui.theme.CompactMetricLabelStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (result.extremeSpreadMOA in 0.01f..1.0f && result.shotCount >= 3) {
                    val isNightVision = LocalNightVisionActive.current
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isNightVision) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            com.eli.ballisticspec.core.designsystem.ui.theme.SubMoaBadgeContainer
                        },
                        contentColor = if (isNightVision) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            com.eli.ballisticspec.core.designsystem.ui.theme.OnSubMoaBadgeContainer
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.badge_sub_moa),
                            style = com.eli.ballisticspec.core.designsystem.ui.theme.MicroBadgeLabelStyle,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }

            val moaText = if (result.shotCount == 1) {
                stringResource(R.string.one_shot)
            } else {
                stringResource(R.string.format_moa_val, result.extremeSpreadMOA)
            }
            BallisticAnimatedCounter(
                value = moaText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

internal fun buildAdjustmentsReport(
    result: ShotGroupResult,
    calibration: TargetCalibration,
    activeGroup: ShotGroup?,
    turretName: String,
    distanceUnitName: String,
    formatResource: (Int, Array<out Any>) -> String
): String {
    fun text(key: Int, vararg arguments: Any) = formatResource(key, arguments)
    val groupName = activeGroup?.name ?: "A"
    val elevationClicks = elevationPrescriptionClicks(result, calibration)
    val elevDir = text(if (elevationClicks >= 0) R.string.direction_up else R.string.direction_down)
    val windDir = text(if (result.windageClicks >= 0) R.string.direction_right else R.string.direction_left)

    return buildString {
        appendLine(text(R.string.target_zero_report_title_format, text(R.string.label_group_name_format, groupName), result.shotCount))
        appendLine(text(R.string.target_zero_report_range_turret_format, text(R.string.add_distance), calibration.distanceValue.toInt(), distanceUnitName, text(R.string.label_turret, turretName)))
        appendLine("----------------------------------------")
        appendLine(text(R.string.target_zero_report_dial_format, text(R.string.turret_elevation_title), text(R.string.label_clicks_format, kotlin.math.abs(elevationClicks)), elevDir, String.format(Locale.US, "%+.2f MOA", result.elevationOffsetMOA)))
        appendLine(text(R.string.target_zero_report_dial_format, text(R.string.turret_windage_title), text(R.string.label_clicks_format, kotlin.math.abs(result.windageClicks)), windDir, String.format(Locale.US, "%+.2f MOA", result.windageOffsetMOA)))
        appendLine("----------------------------------------")
        appendLine(text(R.string.target_zero_report_spread_format, String.format(Locale.US, "%.2f in", result.extremeSpreadInches), String.format(Locale.US, "%.2f MOA", result.extremeSpreadMOA)))
        if (result.meanRadiusInches > 0.001f) {
            appendLine("${text(R.string.label_mean_radius)}:    ${String.format(Locale.US, "%.3f in", result.meanRadiusInches)}")
        }
    }
}
