package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableSet

/**
 * Multi-selection bottom sheet using BallisticSpecBottomSheet and checkboxes.
 * Hardened with immutable collection stability and Lazy keys/contentType.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> BallisticMultiSelectBottomSheet(
    title: String,
    items: ImmutableList<T>,
    selectedItems: ImmutableSet<T>,
    itemLabel: @Composable (T) -> String,
    onConfirmSelection: (ImmutableSet<T>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentSelected = remember(selectedItems) {
        mutableStateListOf<T>().apply { addAll(selectedItems) }
    }

    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = title,
        modifier = modifier,
        trailingAction = {
            BallisticSpecButton(
                onClick = {
                    onConfirmSelection(currentSelected.toImmutableSet())
                    onDismiss()
                },
                text = stringResource(R.string.btn_select),
                variant = BallisticSpecButtonVariant.PRIMARY
            )
        }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
        ) {
            items(
                items = items,
                key = { it.toString() },
                contentType = { "multi_select_row" }
            ) { item ->
                val isChecked = currentSelected.contains(item)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isChecked) currentSelected.remove(item) else currentSelected.add(item)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = itemLabel(item),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (checked) currentSelected.add(item) else currentSelected.remove(item)
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = MaterialTheme.colorScheme.primary,
                            uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticMultiSelectBottomSheetLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticMultiSelectBottomSheet(
            title = "Select Columns",
            items = persistentListOf("Drop", "Windage", "Velocity", "Energy", "Time"),
            selectedItems = persistentSetOf("Drop", "Velocity"),
            itemLabel = { it },
            onConfirmSelection = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticMultiSelectBottomSheetDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticMultiSelectBottomSheet(
            title = "Select Columns",
            items = persistentListOf("Drop", "Windage", "Velocity", "Energy", "Time"),
            selectedItems = persistentSetOf("Drop", "Velocity"),
            itemLabel = { it },
            onConfirmSelection = {},
            onDismiss = {}
        )
    }
}
