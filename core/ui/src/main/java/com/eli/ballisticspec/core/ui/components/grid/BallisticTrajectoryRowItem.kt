package com.eli.ballisticspec.core.ui.components.grid

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTag
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTagVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.TrajectoryPoint
import com.eli.ballisticspec.core.model.deviationUnitSymbol
import com.eli.ballisticspec.core.model.distanceUnitSymbol
import com.eli.ballisticspec.core.model.isMetric
import com.eli.ballisticspec.core.ui.mapper.displayCorrection
import com.eli.ballisticspec.core.ui.mapper.displayEnergy
import com.eli.ballisticspec.core.ui.mapper.displayVelocity
import kotlinx.collections.immutable.ImmutableList
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun TrajectoryRowItem(
    pt: TrajectoryPoint,
    energyUnit: EnergyUnit,
    unitSystem: MeasurementUnitSystem,
    selectedCorrectionUnit: AngularCorrectionUnit,
    activeColumns: ImmutableList<BallisticColumn>,
    scrollState: ScrollState,
    onRemoveCustom: ((Float) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val devVal = if (unitSystem.isMetric) pt.deviationCm else pt.deviationInches
    val devSymbol = unitSystem.deviationUnitSymbol

    val zeroText = stringResource(R.string.badge_zero)
    val badgeText = when {
        pt.isZeroDistance -> zeroText
        devVal > 0f -> "+${"%.1f".format(Locale.US, devVal)} $devSymbol"
        else -> "${"%.1f".format(Locale.US, devVal)} $devSymbol"
    }

    val tagVariant = when {
        pt.isZeroDistance -> BallisticSpecTagVariant.PRIMARY
        devVal >= 0f -> BallisticSpecTagVariant.SUCCESS
        else -> BallisticSpecTagVariant.ERROR
    }

    val isTransonic = pt.machNumber in 0.80f..1.20f
    val isSubsonic = pt.machNumber < 0.80f

    val rowBackgroundColor = when {
        pt.isZeroDistance -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
        isTransonic -> Color(0x33FF5252)
        isSubsonic -> Color(0x229C27B0)
        else -> Color.Transparent
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        shape = MaterialTheme.shapes.small,
        color = rowBackgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 105.dp)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${UnitConverterUtil.formatWholeOrDecimal(pt.distance)} ${unitSystem.distanceUnitSymbol}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (pt.isZeroDistance) FontWeight.Bold else FontWeight.Normal
                    )
                    if (isTransonic) {
                        Spacer(modifier = Modifier.width(4.dp))
                        BallisticSpecTag(
                            label = stringResource(R.string.aerodynamic_transonic_warning),
                            variant = BallisticSpecTagVariant.ERROR
                        )
                    }
                    if (pt.isCustomDistance && onRemoveCustom != null) {
                        IconButton(
                            onClick = { onRemoveCustom(pt.distance) },
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                        ) {
                            Icon(
                                imageVector = BallisticIcons.Close,
                                contentDescription = stringResource(R.string.cd_remove_custom_distance),
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeColumns.filter { it != BallisticColumn.DISTANCE }.forEach { col ->
                    val colMinWidth = when (col) {
                        BallisticColumn.TURRET_CLICKS -> 135.dp
                        BallisticColumn.ELEVATION_ANGLE -> 130.dp
                        BallisticColumn.WINDAGE_AVG, BallisticColumn.WINDAGE_GUST -> 120.dp
                        BallisticColumn.MOVING_LEAD -> 110.dp
                        BallisticColumn.DROP_OFFSET -> 115.dp
                        BallisticColumn.MACH_NUMBER -> 100.dp
                        BallisticColumn.HIT_PROBABILITY -> 105.dp
                        BallisticColumn.DANGER_SPACE -> 125.dp
                        BallisticColumn.MAX_ORDINATE -> 125.dp
                        else -> 110.dp
                    }
                    Box(
                        modifier = Modifier.widthIn(min = colMinWidth),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        when (col) {
                            BallisticColumn.ELEVATION_ANGLE -> {
                                BallisticSpecTag(
                                    label = badgeText,
                                    variant = tagVariant
                                )
                            }
                            BallisticColumn.TURRET_CLICKS -> {
                                Text(
                                    text = pt.displayCorrection(selectedCorrectionUnit),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            BallisticColumn.WINDAGE_AVG -> {
                                val isMil = selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL
                                val wVal = if (isMil) "${"%.1f".format(Locale.US, pt.windageMIL)} MIL" else "${"%.1f".format(Locale.US, pt.windageMOA)} MOA"
                                Text(text = wVal, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.WINDAGE_GUST -> {
                                val isMil = selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL
                                val wgVal = if (isMil) "${"%.1f".format(Locale.US, pt.windageGustMIL)} MIL" else "${"%.1f".format(Locale.US, pt.windageGustMOA)} MOA"
                                Text(text = wgVal, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.MOVING_LEAD -> {
                                val isMil = selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL
                                val lVal = if (isMil) "${"%.1f".format(Locale.US, pt.leadMIL)} MIL" else "${"%.1f".format(Locale.US, pt.leadMOA)} MOA"
                                Text(text = lVal, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.DROP_OFFSET -> {
                                val dropVal = if (unitSystem.isMetric) pt.dropCm else pt.dropInches
                                Text(text = "${"%.1f".format(Locale.US, dropVal)} ${unitSystem.deviationUnitSymbol}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.REMAINING_VELOCITY -> {
                                Text(text = pt.displayVelocity(unitSystem.isMetric), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.MACH_NUMBER -> {
                                Text(
                                    text = stringResource(R.string.col_mach_val_format, pt.machNumber),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isTransonic) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isTransonic) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.FLIGHT_TIME -> {
                                Text(text = stringResource(R.string.unit_time_ms_format, pt.flightTimeMs.roundToInt()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.ENERGY -> {
                                Text(text = pt.displayEnergy(energyUnit), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.HIT_PROBABILITY -> {
                                Text(text = "${pt.hitProbabilityPercent.roundToInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.DANGER_SPACE -> {
                                val dsVal = if (unitSystem.isMetric) pt.dangerSpaceMeters else pt.dangerSpaceYards
                                Text(text = "${"%.1f".format(Locale.US, dsVal)} ${unitSystem.distanceUnitSymbol}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BallisticColumn.MAX_ORDINATE -> {
                                val moVal = if (unitSystem.isMetric) pt.maxOrdinateCm else pt.maxOrdinateInches
                                Text(text = "${"%.1f".format(Locale.US, moVal)} ${unitSystem.deviationUnitSymbol}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            else -> {}
                        }
                    }
                }
            }
        }
    }
}
