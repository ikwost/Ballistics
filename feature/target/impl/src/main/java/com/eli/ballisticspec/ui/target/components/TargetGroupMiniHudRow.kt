package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.ui.mapper.displayName

@Composable
internal fun CompactMiniHudRow(
    result: ShotGroupResult,
    calibration: TargetCalibration,
    onExpand: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val elevationClicks = elevationPrescriptionClicks(result, calibration)

    Row(
        modifier = Modifier.fillMaxWidth().clickable(interactionSource = interactionSource, indication = null, onClick = onExpand),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (elevationClicks == 0 && result.windageClicks == 0) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.turret_zeroed_title),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                val elevColor = if (elevationClicks >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                val elevIcon = if (elevationClicks >= 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = elevColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, elevColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = elevIcon,
                            contentDescription = null,
                            tint = elevColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = kotlin.math.abs(elevationClicks).toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            fontWeight = FontWeight.Black,
                            color = elevColor
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (elevationClicks >= 0) stringResource(R.string.direction_up) else stringResource(R.string.direction_down),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = elevColor
                        )
                    }
                }

                val windColor = MaterialTheme.colorScheme.secondary
                val windIcon = if (result.windageClicks >= 0) Icons.Filled.ArrowForward else Icons.Filled.ArrowBack
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = windColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, windColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = windIcon,
                            contentDescription = null,
                            tint = windColor,
                            modifier = Modifier.size(12.dp).testTag("t17-compact-wind")
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = kotlin.math.abs(result.windageClicks).toString(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            fontWeight = FontWeight.Black,
                            color = windColor
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (result.windageClicks >= 0) stringResource(R.string.direction_right) else stringResource(R.string.direction_left),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            fontWeight = FontWeight.Bold,
                            color = windColor
                        )
                    }
                }
            }
        }

        val spreadText = if (calibration.unit == MeasurementUnit.INCHES) {
            stringResource(R.string.scale_inches_format, result.extremeSpreadInches)
        } else {
            stringResource(R.string.scale_cm_format, result.extremeSpreadCm)
        }

        Text(
            text = "$spreadText (${stringResource(R.string.format_moa_val, result.extremeSpreadMOA)})",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TurretIncrementBottomSheet(
    currentIncrement: TurretIncrement,
    onSelectIncrement: (TurretIncrement) -> Unit,
    onDismiss: () -> Unit
) {
    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.label_turret_clicks)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TurretIncrement.entries.forEach { option ->
                val isSelected = option == currentIncrement
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f),
                    border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.RadioButton) {
                            onSelectIncrement(option)
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            val technicalValues = when (option) {
                                TurretIncrement.MOA_QUARTER -> Triple("0.25 MOA", "0.26 in", "100 yd")
                                TurretIncrement.MOA_HALF -> Triple("0.50 MOA", "0.52 in", "100 yd")
                                TurretIncrement.MOA_EIGHTH -> Triple("0.125 MOA", "0.13 in", "100 yd")
                                TurretIncrement.MIL_TENTH -> Triple("0.1 MIL", "1.0 cm", "100 m")
                                TurretIncrement.MIL_HALF_TENTH -> Triple("0.05 MIL", "0.5 cm", "100 m")
                            }
                            val subtext = stringResource(R.string.target_turret_increment_explanation_format,
                                technicalValues.first, technicalValues.second, technicalValues.third)
                            Text(
                                text = subtext,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
