package com.eli.testai.ui.components.picker

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

sealed class PickerWheelEntry<out T> {
    data class Option<T>(val item: T) : PickerWheelEntry<T>()
    data class Custom(val label: String) : PickerWheelEntry<Nothing>()
}

/**
 * Material 3 Modal BottomSheet hosting the iOS Wheel Drum Picker.
 * Includes "Custom..." directly inside the carousel wheel drum.
 * Tapping an item inside the carousel or dismissing the sheet commits selection as "Select".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> PickerBottomSheet(
    title: String,
    items: List<T>,
    selectedItem: T,
    itemLabel: @Composable (T) -> String,
    onOptionSelected: (T) -> Unit,
    onDismiss: () -> Unit,
    onCustomClicked: (() -> Unit)? = null,
    customOptionLabel: String = "Custom...",
    customContent: (@Composable (onDismissSheet: () -> Unit) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasCustom = onCustomClicked != null || customContent != null

    val wheelEntries: List<PickerWheelEntry<T>> = remember(items, hasCustom, customOptionLabel) {
        val options = items.map { PickerWheelEntry.Option(it) }
        if (hasCustom) {
            options + PickerWheelEntry.Custom(customOptionLabel)
        } else {
            options
        }
    }

    val initialIndex = remember(wheelEntries, selectedItem) {
        val found = wheelEntries.indexOfFirst { it is PickerWheelEntry.Option && it.item == selectedItem }
        if (found >= 0) found else 0
    }

    var draftIndex by remember { mutableIntStateOf(initialIndex) }
    var isCustomMode by remember { mutableStateOf(false) }

    val commitSelectionAtIndex: (Int) -> Unit = { index ->
        if (index in wheelEntries.indices) {
            when (val entry = wheelEntries[index]) {
                is PickerWheelEntry.Option -> {
                    onOptionSelected(entry.item)
                    onDismiss()
                }
                is PickerWheelEntry.Custom -> {
                    if (customContent != null) {
                        isCustomMode = true
                    } else {
                        onCustomClicked?.invoke()
                        onDismiss()
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (!isCustomMode) {
                commitSelectionAtIndex(draftIndex)
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isCustomMode) {
                    IconButton(onClick = { isCustomMode = false }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to list",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Custom $title",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Button(
                        onClick = { commitSelectionAtIndex(draftIndex) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Select",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Body Content (Wheel Picker or Custom In-Sheet Input)
            AnimatedContent(
                targetState = isCustomMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "PickerCustomModeTransition"
            ) { inCustom ->
                if (inCustom && customContent != null) {
                    customContent(onDismiss)
                } else {
                    if (wheelEntries.isNotEmpty()) {
                        IosWheelPicker(
                            items = wheelEntries,
                            initialSelectedIndex = draftIndex,
                            onSelectedIndexChanged = { newIndex ->
                                draftIndex = newIndex
                            },
                            onItemClick = { index ->
                                commitSelectionAtIndex(index)
                            },
                            itemLabel = { entry ->
                                when (entry) {
                                    is PickerWheelEntry.Option -> itemLabel(entry.item)
                                    is PickerWheelEntry.Custom -> entry.label
                                }
                            },
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Text(
                            text = "No options available",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
