package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.eli.testai.R
import com.eli.testai.domain.model.AngularCorrectionUnit
import com.eli.testai.domain.model.BallisticColumn
import com.eli.testai.domain.model.TrajectoryPoint
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.ui.ballistics.BallisticTableUiAction
import com.eli.testai.ui.ballistics.BallisticTableUiState

@Composable
fun BallisticTableDataGrid(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val activeColumns = BallisticColumn.entries.filter { state.selectedColumns.contains(it) }
            var showScopeUnitMenu by remember { mutableStateOf(false) }
            var showElevationUnitMenu by remember { mutableStateOf(false) }
            val tableHorizontalScrollState = rememberScrollState()

            // Table Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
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
                            BallisticColumn.SCOPE_CORRECTION -> 135.dp
                            BallisticColumn.ELEVATION -> 130.dp
                            else -> 110.dp
                        }
                        Box(
                            modifier = Modifier.widthIn(min = colMinWidth),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (col == BallisticColumn.SCOPE_CORRECTION) {
                                Box {
                                    Surface(
                                        onClick = { showScopeUnitMenu = true },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = stringResource(R.string.col_scope_header_format, state.selectedCorrectionUnit.symbol),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontSize = 11.sp
                                            )
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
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
                                                    onAction(BallisticTableUiAction.SelectCorrectionUnit(unit))
                                                    showScopeUnitMenu = false
                                                },
                                                trailingIcon = {
                                                    if (unit == state.selectedCorrectionUnit) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            } else if (col == BallisticColumn.ELEVATION) {
                                Box {
                                    Surface(
                                        onClick = { showElevationUnitMenu = true },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = stringResource(R.string.col_elevation_header_format, state.unitSystem.deviationUnitSymbol),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontSize = 11.sp
                                            )
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = stringResource(R.string.select_elevation_unit_cd),
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.height(16.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showElevationUnitMenu,
                                        onDismissRequest = { showElevationUnitMenu = false }
                                    ) {
                                        TrajectoryUnitSystem.entries.forEach { unitSys ->
                                            DropdownMenuItem(
                                                text = { Text(unitSys.displayName) },
                                                onClick = {
                                                    onAction(BallisticTableUiAction.ToggleUnitSystem(unitSys))
                                                    showElevationUnitMenu = false
                                                },
                                                trailingIcon = {
                                                    if (unitSys == state.unitSystem) {
                                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            } else {
                                val headerText = when (col) {
                                    BallisticColumn.VELOCITY -> stringResource(R.string.col_speed_header_format, if (state.isMetric) "m/s" else "fps")
                                    BallisticColumn.ENERGY -> stringResource(R.string.col_energy_header_format, if (state.isMetric) "J" else "ft-lb")
                                    BallisticColumn.FLIGHT_TIME -> stringResource(R.string.col_time_header)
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

            HorizontalDivider()

            state.result.points.forEach { pt ->
                TrajectoryRowItem(
                    pt = pt,
                    state = state,
                    activeColumns = activeColumns,
                    scrollState = tableHorizontalScrollState,
                    onRemoveCustom = { onAction(BallisticTableUiAction.RemoveCustomDistance(it)) }
                )
            }
        }
    }
}

@Composable
private fun TrajectoryRowItem(
    pt: TrajectoryPoint,
    state: BallisticTableUiState.Success,
    activeColumns: List<BallisticColumn>,
    scrollState: androidx.compose.foundation.ScrollState,
    onRemoveCustom: (Float) -> Unit
) {
    val devVal = if (state.isMetric) pt.deviationCm else pt.deviationInches
    val devSymbol = state.unitSystem.deviationUnitSymbol

    val badgeBg = when {
        pt.isZeroDistance -> MaterialTheme.colorScheme.primary
        devVal >= 0f -> Color(0xFF2E7D32)
        else -> MaterialTheme.colorScheme.error
    }

    val zeroText = stringResource(R.string.badge_zero)
    val badgeText = when {
        pt.isZeroDistance -> zeroText
        devVal > 0f -> "+${"%.1f".format(devVal)} $devSymbol"
        else -> "${"%.1f".format(devVal)} $devSymbol"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (pt.isZeroDistance) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else Color.Transparent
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
                        text = "${pt.distance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (pt.isZeroDistance) FontWeight.Bold else FontWeight.Normal
                    )
                    if (pt.isCustomDistance) {
                        IconButton(
                            onClick = { onRemoveCustom(pt.distance) },
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .height(20.dp)
                                .width(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_remove_custom_distance),
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier
                                    .height(14.dp)
                                    .width(14.dp)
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
                        BallisticColumn.SCOPE_CORRECTION -> 135.dp
                        BallisticColumn.ELEVATION -> 130.dp
                        else -> 110.dp
                    }
                    Box(
                        modifier = Modifier.widthIn(min = colMinWidth),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        when (col) {
                            BallisticColumn.ELEVATION -> {
                                Badge(
                                    containerColor = badgeBg,
                                    contentColor = Color.White,
                                    modifier = Modifier.padding(vertical = 2.dp, horizontal = 6.dp)
                                ) {
                                    Text(badgeText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            BallisticColumn.SCOPE_CORRECTION -> {
                                Text(
                                    text = pt.displayCorrection(state.selectedCorrectionUnit),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            BallisticColumn.VELOCITY -> {
                                Text(
                                    text = pt.displayVelocity(state.isMetric),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.ENERGY -> {
                                Text(
                                    text = pt.displayEnergy(state.isMetric),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BallisticColumn.FLIGHT_TIME -> {
                                Text(
                                    text = "${pt.flightTimeMs.toInt()} ms",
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
