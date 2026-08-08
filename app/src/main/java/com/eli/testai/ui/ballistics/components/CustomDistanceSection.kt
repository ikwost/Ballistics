package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.domain.model.BallisticColumn
import com.eli.testai.ui.ballistics.BallisticTableUiAction
import com.eli.testai.ui.ballistics.BallisticTableUiState
import com.eli.testai.ui.components.picker.MultiSelectBottomSheet

@Composable
fun CustomDistanceSection(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var showAddColumnMenu by remember { mutableStateOf(false) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedTextField(
            value = state.customDistanceInputText,
            onValueChange = { onAction(BallisticTableUiAction.UpdateCustomDistanceInput(it)) },
            label = {
                Text(
                    text = stringResource(R.string.distance_label_format, state.unitSystem.distanceUnitSymbol),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    onAction(BallisticTableUiAction.AddCustomDistance)
                    keyboardController?.hide()
                }
            ),
            singleLine = true
        )

        Button(
            onClick = {
                onAction(BallisticTableUiAction.AddCustomDistance)
                keyboardController?.hide()
            },
            modifier = Modifier.height(56.dp),
            contentPadding = PaddingValues(horizontal = 10.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(2.dp))
            Text(stringResource(R.string.add_distance))
        }

        Box(modifier = Modifier.align(Alignment.Bottom)) {
            OutlinedButton(
                onClick = { showAddColumnMenu = true },
                modifier = Modifier.height(56.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(2.dp))
                Text(stringResource(R.string.btn_column))
            }

            if (showAddColumnMenu) {
                MultiSelectBottomSheet(
                    title = stringResource(R.string.add_remove_columns_title),
                    items = BallisticColumn.entries.filter { it.isRemovable },
                    selectedItems = state.selectedColumns,
                    itemLabel = { it.title },
                    onItemToggled = { col -> onAction(BallisticTableUiAction.ToggleColumn(col)) },
                    onDismiss = { showAddColumnMenu = false }
                )
            }
        }
    }
}
