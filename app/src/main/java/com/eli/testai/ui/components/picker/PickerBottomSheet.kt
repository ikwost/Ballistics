package com.eli.testai.ui.components.picker

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.R

sealed class PickerWheelEntry<out T> {
    data class Option<T>(val item: T) : PickerWheelEntry<T>()
    data class Custom(val label: String) : PickerWheelEntry<Nothing>()
}

enum class PickerSheetViewMode {
    WHEEL_PICKER,
    CUSTOM_INPUT,
    EXPLANATION
}

/**
 * Material 3 Modal BottomSheet hosting the iOS Wheel Drum Picker with dynamic parameter explanations.
 * Supports in-sheet explanation view with active selection specs, custom input swap, and tap-to-select.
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
    customOptionLabel: String? = null,
    customContent: (@Composable (onDismissSheet: () -> Unit) -> Unit)? = null,
    explanation: ParameterExplanation? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasCustom = onCustomClicked != null || customContent != null

    val defaultCustomLabel = stringResource(R.string.custom_option_default)
    val effectiveCustomOptionLabel = customOptionLabel ?: defaultCustomLabel

    val wheelEntries: List<PickerWheelEntry<T>> = remember(items, hasCustom, effectiveCustomOptionLabel) {
        val options = items.map { PickerWheelEntry.Option(it) }
        if (hasCustom) {
            options + PickerWheelEntry.Custom(effectiveCustomOptionLabel)
        } else {
            options
        }
    }

    val initialIndex = remember(wheelEntries, selectedItem) {
        val found = wheelEntries.indexOfFirst { it is PickerWheelEntry.Option && it.item == selectedItem }
        if (found >= 0) found else 0
    }

    var draftIndex by remember { mutableIntStateOf(initialIndex) }
    var viewMode by remember { mutableStateOf(PickerSheetViewMode.WHEEL_PICKER) }

    val commitSelectionAtIndex: (Int) -> Unit = { index ->
        if (index in wheelEntries.indices) {
            when (val entry = wheelEntries[index]) {
                is PickerWheelEntry.Option -> {
                    onOptionSelected(entry.item)
                    onDismiss()
                }
                is PickerWheelEntry.Custom -> {
                    if (customContent != null) {
                        viewMode = PickerSheetViewMode.CUSTOM_INPUT
                    } else {
                        onCustomClicked?.invoke()
                        onDismiss()
                    }
                }
            }
        }
    }

    val activeSelectedItem: Any? = remember(draftIndex, wheelEntries) {
        if (draftIndex in wheelEntries.indices) {
            when (val entry = wheelEntries[draftIndex]) {
                is PickerWheelEntry.Option -> entry.item
                is PickerWheelEntry.Custom -> entry.label
            }
        } else null
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (viewMode == PickerSheetViewMode.WHEEL_PICKER) {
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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (viewMode) {
                        PickerSheetViewMode.CUSTOM_INPUT -> {
                            IconButton(onClick = { viewMode = PickerSheetViewMode.WHEEL_PICKER }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back_to_list),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            AutoResizeText(
                                text = stringResource(R.string.custom_title_format, title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                minFontSize = 13.sp,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }

                        PickerSheetViewMode.EXPLANATION -> {
                            IconButton(onClick = { viewMode = PickerSheetViewMode.WHEEL_PICKER }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back_to_list),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            AutoResizeText(
                                text = stringResource(R.string.info_title_format, title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                minFontSize = 13.sp,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }

                        PickerSheetViewMode.WHEEL_PICKER -> {
                            AutoResizeText(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                minFontSize = 13.sp,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (explanation != null) {
                                IconButton(onClick = { viewMode = PickerSheetViewMode.EXPLANATION }) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = stringResource(R.string.cd_parameter_explanation),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (viewMode != PickerSheetViewMode.CUSTOM_INPUT) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { commitSelectionAtIndex(draftIndex) },
                        modifier = Modifier.defaultMinSize(minWidth = 72.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.btn_select),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Body Content (Wheel Picker, Custom Input, or Parameter Explanation)
            AnimatedContent(
                targetState = viewMode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "PickerSheetViewModeTransition"
            ) { mode ->
                when (mode) {
                    PickerSheetViewMode.EXPLANATION -> {
                        if (explanation != null) {
                            ParameterExplanationContentView(
                                explanation = explanation,
                                activeSelectedItem = activeSelectedItem
                            )
                        }
                    }
                    PickerSheetViewMode.CUSTOM_INPUT -> {
                        if (customContent != null) {
                            customContent(onDismiss)
                        }
                    }
                    PickerSheetViewMode.WHEEL_PICKER -> {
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
                                text = stringResource(R.string.no_options_available),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PickerBottomSheetLongTitlePreview() {
    MaterialTheme {
        PickerBottomSheet(
            title = "Long Parameter Title With Multiple Extra Words That Tests Header Layout Space",
            items = listOf("Option 1", "Option 2", "Option 3"),
            selectedItem = "Option 1",
            itemLabel = { it },
            onOptionSelected = {},
            onDismiss = {}
        )
    }
}
