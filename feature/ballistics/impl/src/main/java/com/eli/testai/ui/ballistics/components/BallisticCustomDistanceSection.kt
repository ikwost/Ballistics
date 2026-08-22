package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecButton
import com.eli.testai.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.testai.core.model.BallisticColumn
import com.eli.testai.core.model.distanceUnitSymbol
import com.eli.testai.core.ui.components.picker.BallisticMultiSelectBottomSheet
import com.eli.testai.core.ui.components.picker.BallisticPickerBottomSheet
import com.eli.testai.core.ui.components.picker.CustomValueInputContent
import com.eli.testai.core.ui.components.picker.ParameterExplanations
import com.eli.testai.core.ui.mapper.title
import com.eli.testai.ui.ballistics.BallisticTableUiAction
import com.eli.testai.ui.ballistics.BallisticTableUiState

@Composable
fun BallisticCustomDistanceSection(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDistanceSheet by remember { mutableStateOf(false) }
    var showAddColumnMenu by remember { mutableStateOf(false) }

    val presetDistances = remember {
        listOf(25f, 50f, 75f, 100f, 150f, 200f, 250f, 300f, 400f, 500f, 600f, 800f, 1000f)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Add Distance Button
        BallisticSpecButton(
            onClick = { showAddDistanceSheet = true },
            text = stringResource(R.string.add_distance),
            icon = Icons.Default.Add,
            variant = BallisticSpecButtonVariant.PRIMARY,
            modifier = Modifier.weight(1f)
        )

        // 2. Add Column Button
        Box(modifier = Modifier.weight(1f)) {
            BallisticSpecButton(
                onClick = { showAddColumnMenu = true },
                text = stringResource(R.string.btn_column),
                icon = Icons.Default.Add,
                variant = BallisticSpecButtonVariant.OUTLINED,
                modifier = Modifier.fillMaxWidth()
            )

            if (showAddColumnMenu) {
                BallisticMultiSelectBottomSheet(
                    title = stringResource(R.string.add_remove_columns_title),
                    items = BallisticColumn.entries.filter { it.isRemovable },
                    selectedItems = state.selectedColumns,
                    itemLabel = { it.title },
                    onConfirmSelection = { selectedSet ->
                        // Toggle columns to match selectedSet
                        val removable = BallisticColumn.entries.filter { it.isRemovable }
                        removable.forEach { col ->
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
            items = presetDistances,
            selectedItem = presetDistances[3],
            itemLabel = { "${it.toInt()} $distanceSymbol" },
            onOptionSelected = { dist ->
                onAction(BallisticTableUiAction.UpdateCustomDistanceInput(dist.toInt().toString()))
                onAction(BallisticTableUiAction.AddCustomDistance)
            },
            onDismiss = { showAddDistanceSheet = false },
            customContent = { onDismissSheet ->
                CustomValueInputContent(
                    label = customInputLabel,
                    currentValue = "",
                    onDismiss = onDismissSheet,
                    onApply = { dist ->
                        onAction(BallisticTableUiAction.UpdateCustomDistanceInput(dist.toInt().toString()))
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

