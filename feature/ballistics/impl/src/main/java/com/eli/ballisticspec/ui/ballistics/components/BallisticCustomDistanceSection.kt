package com.eli.ballisticspec.ui.ballistics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.distanceUnitSymbol
import com.eli.ballisticspec.core.ui.components.picker.BallisticMultiSelectBottomSheet
import com.eli.ballisticspec.core.ui.components.picker.BallisticPickerBottomSheet
import com.eli.ballisticspec.core.ui.components.picker.CustomValueInputContent
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import com.eli.ballisticspec.core.ui.mapper.title
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiAction
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet

private val PresetDistances = persistentListOf(25f, 50f, 75f, 100f, 150f, 200f, 250f, 300f, 400f, 500f, 600f, 800f, 1000f)
private val RemovableColumns = BallisticColumn.entries.filter { it.isRemovable }.toImmutableList()

@Composable
fun BallisticCustomDistanceSection(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDistanceSheet by remember { mutableStateOf(false) }
    var showAddColumnMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Add Distance Button
        BallisticSpecButton(
            onClick = { showAddDistanceSheet = true },
            text = stringResource(R.string.add_distance),
            icon = BallisticIcons.Add,
            variant = BallisticSpecButtonVariant.PRIMARY,
            modifier = Modifier.weight(1f)
        )

        // 2. Add Column Button
        Box(modifier = Modifier.weight(1f)) {
            BallisticSpecButton(
                onClick = { showAddColumnMenu = true },
                text = stringResource(R.string.btn_column),
                icon = BallisticIcons.Add,
                variant = BallisticSpecButtonVariant.OUTLINED,
                modifier = Modifier.fillMaxWidth()
            )

            if (showAddColumnMenu) {
                BallisticMultiSelectBottomSheet(
                    title = stringResource(R.string.add_remove_columns_title),
                    items = RemovableColumns,
                    selectedItems = state.selectedColumns.toImmutableSet(),
                    itemLabel = { it.title },
                    onConfirmSelection = { selectedSet ->
                        // Toggle columns to match selectedSet
                        RemovableColumns.forEach { col ->
                            val isCurrentlySelected = state.selectedColumns.contains(col)
                            val isNewlySelected = selectedSet.contains(col)
                            if (isCurrentlySelected != isNewlySelected) {
                                onAction(BallisticTableUiAction.ToggleColumn(col))
                            }
                        }
                    },
                    onDismiss = { showAddColumnMenu = false }
                )
            }
        }
    }

    // Add Distance BottomSheet
    if (showAddDistanceSheet) {
        val errMin1 = stringResource(R.string.err_min_1)
        val errMax2000 = stringResource(R.string.err_max_2000)
        val distanceSymbol = state.unitSystem.distanceUnitSymbol
        val customInputLabel = stringResource(R.string.distance_label_format, distanceSymbol)

        BallisticPickerBottomSheet(
            title = stringResource(R.string.add_distance),
            items = PresetDistances,
            selectedItem = PresetDistances[3],
            itemLabel = { "${UnitConverterUtil.formatWholeOrDecimal(it)} $distanceSymbol" },
            onOptionSelected = { dist ->
                onAction(BallisticTableUiAction.UpdateCustomDistanceInput(UnitConverterUtil.formatWholeOrDecimal(dist)))
                onAction(BallisticTableUiAction.AddCustomDistance)
            },
            onDismiss = { showAddDistanceSheet = false },
            customContent = { onDismissSheet ->
                CustomValueInputContent(
                    label = customInputLabel,
                    currentValue = "",
                    onDismiss = onDismissSheet,
                    onApply = { dist ->
                        onAction(BallisticTableUiAction.UpdateCustomDistanceInput(UnitConverterUtil.formatWholeOrDecimal(dist)))
                        onAction(BallisticTableUiAction.AddCustomDistance)
                    },
                    validate = { value ->
                        when {
                            value < 1f -> errMin1
                            value > 2000f -> errMax2000
                            else -> null
                        }
                    },
                    keyboardType = KeyboardType.Number
                )
            },
            explanation = ParameterExplanations.TARGET_DISTANCE
        )
    }
}
