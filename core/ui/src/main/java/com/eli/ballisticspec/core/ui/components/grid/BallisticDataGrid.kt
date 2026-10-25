package com.eli.ballisticspec.core.ui.components.grid

import com.eli.ballisticspec.core.model.EnergyUnit
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTag
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTagVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.TrajectoryPoint
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.deviationUnitSymbol
import com.eli.ballisticspec.core.model.distanceUnitSymbol
import com.eli.ballisticspec.core.model.isMetric
import com.eli.ballisticspec.core.ui.mapper.displayCorrection
import com.eli.ballisticspec.core.ui.mapper.displayEnergy
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.core.ui.mapper.displayVelocity
import com.eli.ballisticspec.core.ui.mapper.title
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

/**
 * Universal tabular exterior ballistics data grid with sticky leading distance column,
 * horizontal metric scrolling, scope unit dropdown switching, and custom distance dismissal.
 */
@Composable
fun BallisticDataGrid(
    points: ImmutableList<TrajectoryPoint>,
    selectedColumns: ImmutableSet<BallisticColumn>,
    unitSystem: MeasurementUnitSystem,
    selectedCorrectionUnit: AngularCorrectionUnit,
    onCorrectionUnitChanged: (AngularCorrectionUnit) -> Unit,
    modifier: Modifier = Modifier,
    onRemoveCustomDistance: ((Float) -> Unit)? = null,
    energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS
) {
    BallisticSpecCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        val activeColumns = remember(selectedColumns) {
            BallisticColumn.entries.filter { selectedColumns.contains(it) }.toImmutableList()
        }
        var showScopeUnitMenu by remember { mutableStateOf(false) }
        val tableHorizontalScrollState = rememberScrollState()

        // Table Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Sticky Left Column Header: Distance
            Box(
                modifier = Modifier
                    .widthIn(min = 105.dp)
                    .padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = stringResource(R.string.col_distance_header),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Scrollable Optional Column Headers
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(tableHorizontalScrollState),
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
                        if (col == BallisticColumn.TURRET_CLICKS) {
                            Box {
                                Surface(
                                    onClick = { showScopeUnitMenu = true },
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.col_scope_header_format, selectedCorrectionUnit.symbol),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            fontSize = 11.sp
                                        )
                                        Icon(
                                            imageVector = BallisticIcons.ArrowDropDown,
                                            contentDescription = stringResource(R.string.select_scope_unit_cd),
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.height(16.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showScopeUnitMenu,
                                    onDismissRequest = { showScopeUnitMenu = false }
                                ) {
                                    AngularCorrectionUnit.entries.forEach { unit ->
                                        DropdownMenuItem(
                                            text = { Text(unit.displayName) },
                                            onClick = {
                                                onCorrectionUnitChanged(unit)
                                                showScopeUnitMenu = false
                                            },
                                            trailingIcon = {
                                                if (unit == selectedCorrectionUnit) {
                                                    Icon(BallisticIcons.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        } else if (col == BallisticColumn.ELEVATION_ANGLE) {
                            Text(
                                text = stringResource(R.string.col_elevation_header_format, unitSystem.deviationUnitSymbol),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val headerText = when (col) {
                                BallisticColumn.WINDAGE_AVG -> stringResource(R.string.col_windage_avg_header)
                                BallisticColumn.WINDAGE_GUST -> stringResource(R.string.col_windage_gust_header)
                                BallisticColumn.MOVING_LEAD -> stringResource(R.string.col_moving_lead_header)
                                BallisticColumn.DROP_OFFSET -> "${stringResource(R.string.col_drop_offset).uppercase()} (${unitSystem.deviationUnitSymbol})"
                                BallisticColumn.REMAINING_VELOCITY -> stringResource(R.string.col_speed_header_format, if (unitSystem.isMetric) "m/s" else "fps")
                                BallisticColumn.MACH_NUMBER -> stringResource(R.string.col_mach_header)
                                BallisticColumn.FLIGHT_TIME -> stringResource(R.string.col_time_header)
                                BallisticColumn.ENERGY -> stringResource(R.string.col_energy_header_format, energyUnit.symbol)
                                BallisticColumn.HIT_PROBABILITY -> stringResource(R.string.col_hit_prob_header)
                                BallisticColumn.DANGER_SPACE -> "${stringResource(R.string.col_danger_space_header)} (${unitSystem.distanceUnitSymbol})"
                                BallisticColumn.MAX_ORDINATE -> "${stringResource(R.string.col_max_ordinate_header)} (${unitSystem.deviationUnitSymbol})"
                                else -> col.title.uppercase()
                            }
                            Text(
                                text = headerText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

        points.forEach { pt ->
            TrajectoryRowItem(
                pt = pt,
                energyUnit = energyUnit,
                unitSystem = unitSystem,
                selectedCorrectionUnit = selectedCorrectionUnit,
                activeColumns = activeColumns,
                scrollState = tableHorizontalScrollState,
                onRemoveCustom = onRemoveCustomDistance
            )
        }
    }
}

@Composable
private fun TrajectoryRowItem(
    pt: TrajectoryPoint,
    energyUnit: EnergyUnit,
    unitSystem: MeasurementUnitSystem,
    selectedCorrectionUnit: AngularCorrectionUnit,
    activeColumns: ImmutableList<BallisticColumn>,
    scrollState: androidx.compose.foundation.ScrollState,
    onRemoveCustom: ((Float) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val devVal = if (unitSystem.isMetric) pt.deviationCm else pt.deviationInches
    val devSymbol = unitSystem.deviationUnitSymbol

    val zeroText = stringResource(R.string.badge_zero)
    val badgeText = when {
        pt.isZeroDistance -> zeroText
        devVal > 0f -> "+${"%.1f".format(devVal)} $devSymbol"
        else -> "${"%.1f".format(devVal)} $devSymbol"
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
                                val wVal = if (selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL) {
                                    "${"%.1f".format(pt.windageMIL)} MIL"
                                } else {
                                    "${"%.1f".format(pt.windageMOA)} MOA"
                                }
                                Text(
                                    text = wVal,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.WINDAGE_GUST -> {
                                val wgVal = if (selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL) {
                                    "${"%.1f".format(pt.windageGustMIL)} MIL"
                                } else {
                                    "${"%.1f".format(pt.windageGustMOA)} MOA"
                                }
                                Text(
                                    text = wgVal,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.MOVING_LEAD -> {
                                val lVal = if (selectedCorrectionUnit == AngularCorrectionUnit.MIL || selectedCorrectionUnit == AngularCorrectionUnit.CLICKS_MIL) {
                                    "${"%.1f".format(pt.leadMIL)} MIL"
                                } else {
                                    "${"%.1f".format(pt.leadMOA)} MOA"
                                }
                                Text(
                                    text = lVal,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.DROP_OFFSET -> {
                                val dropVal = if (unitSystem.isMetric) pt.dropCm else pt.dropInches
                                Text(
                                    text = "${"%.1f".format(dropVal)} ${unitSystem.deviationUnitSymbol}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.REMAINING_VELOCITY -> {
                                Text(
                                    text = pt.displayVelocity(unitSystem.isMetric),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.MACH_NUMBER -> {
                                Text(
                                    text = "M ${"%.2f".format(pt.machNumber)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isTransonic) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isTransonic) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.FLIGHT_TIME -> {
                                Text(
                                    text = "${pt.flightTimeMs.roundToInt()} ms",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.ENERGY -> {
                                Text(
                                    text = pt.displayEnergy(energyUnit),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.HIT_PROBABILITY -> {
                                Text(
                                    text = "${pt.hitProbabilityPercent.roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.DANGER_SPACE -> {
                                val dsVal = if (unitSystem.isMetric) pt.dangerSpaceMeters else pt.dangerSpaceYards
                                Text(
                                    text = "${"%.1f".format(dsVal)} ${unitSystem.distanceUnitSymbol}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.MAX_ORDINATE -> {
                                val moVal = if (unitSystem.isMetric) pt.maxOrdinateCm else pt.maxOrdinateInches
                                Text(
                                    text = "${"%.1f".format(moVal)} ${unitSystem.deviationUnitSymbol}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            else -> {}
                        }
                    }
                }
            }
        }
    }
}
