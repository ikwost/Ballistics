package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

sealed class BallisticPickerWheelEntry<out T> {
    data class Option<T>(val item: T) : BallisticPickerWheelEntry<T>()
    data class Custom(val label: String) : BallisticPickerWheelEntry<Nothing>()
}

enum class BallisticPickerSheetViewMode {
    WHEEL_PICKER,
    CUSTOM_INPUT,
    EXPLANATION
}

/**
 * Modal BottomSheet hosting the 3D drum wheel picker with dynamic parameter explanations.
 * Supports in-sheet explanation view, custom input swap, and tap selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> BallisticPickerBottomSheet(
    title: String,
    items: ImmutableList<T>,
    selectedItem: T,
    itemLabel: @Composable (T) -> String,
    onOptionSelected: (T) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCustomClicked: (() -> Unit)? = null,
    customOptionLabel: String? = null,
    customContent: (@Composable (onDismissSheet: () -> Unit) -> Unit)? = null,
    explanation: ParameterExplanation? = null
) {
    val hasCustom = onCustomClicked != null || customContent != null
    val defaultCustomLabel = stringResource(R.string.custom_option_default)
    val effectiveCustomOptionLabel = customOptionLabel ?: defaultCustomLabel

    val wheelEntries: ImmutableList<BallisticPickerWheelEntry<T>> = remember(items, hasCustom, effectiveCustomOptionLabel) {
        val options: List<BallisticPickerWheelEntry<T>> = items.map { BallisticPickerWheelEntry.Option(it) }
        if (hasCustom) {
            (options + BallisticPickerWheelEntry.Custom(effectiveCustomOptionLabel)).toImmutableList()
        } else {
            options.toImmutableList()
        }
    }

    val initialIndex = remember(wheelEntries, selectedItem) {
        val found = wheelEntries.indexOfFirst { it is BallisticPickerWheelEntry.Option && it.item == selectedItem }
        if (found >= 0) found else 0
    }

    var draftIndex by remember { mutableIntStateOf(initialIndex) }
    var viewMode by remember { mutableStateOf(BallisticPickerSheetViewMode.WHEEL_PICKER) }

    val commitSelectionAtIndex: (Int) -> Unit = { index ->
        if (index in wheelEntries.indices) {
            when (val entry = wheelEntries[index]) {
                is BallisticPickerWheelEntry.Option -> {
                    onOptionSelected(entry.item)
                    onDismiss()
                }
                is BallisticPickerWheelEntry.Custom -> {
                    if (customContent != null) {
                        viewMode = BallisticPickerSheetViewMode.CUSTOM_INPUT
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
                is BallisticPickerWheelEntry.Option -> entry.item
                is BallisticPickerWheelEntry.Custom -> entry.label
            }
        } else null
    }

    BallisticSpecBottomSheet(
        onDismissRequest = {
            if (viewMode == BallisticPickerSheetViewMode.WHEEL_PICKER) {
                commitSelectionAtIndex(draftIndex)
            } else {
                onDismiss()
            }
        },
        modifier = modifier,
        navigationIcon = if (viewMode != BallisticPickerSheetViewMode.WHEEL_PICKER) {
            {
                IconButton(onClick = { viewMode = BallisticPickerSheetViewMode.WHEEL_PICKER }) {
                    Icon(
                        imageVector = BallisticIcons.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_list),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else null,
        title = when (viewMode) {
            BallisticPickerSheetViewMode.CUSTOM_INPUT -> stringResource(R.string.custom_title_format, title)
            BallisticPickerSheetViewMode.EXPLANATION -> stringResource(R.string.info_title_format, title)
            BallisticPickerSheetViewMode.WHEEL_PICKER -> title
        },
        trailingAction = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (viewMode == BallisticPickerSheetViewMode.WHEEL_PICKER && explanation != null) {
                    IconButton(onClick = { viewMode = BallisticPickerSheetViewMode.EXPLANATION }) {
                        Icon(
                            imageVector = BallisticIcons.Info,
                            contentDescription = stringResource(R.string.cd_parameter_explanation),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (viewMode != BallisticPickerSheetViewMode.CUSTOM_INPUT) {
                    Spacer(modifier = Modifier.width(8.dp))
                    BallisticSpecButton(
                        onClick = { commitSelectionAtIndex(draftIndex) },
                        text = stringResource(R.string.btn_select),
                        variant = BallisticSpecButtonVariant.PRIMARY
                    )
                }
            }
        }
    ) {
        AnimatedContent(
            targetState = viewMode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "BallisticPickerSheetViewModeTransition"
        ) { mode ->
            when (mode) {
                BallisticPickerSheetViewMode.EXPLANATION -> {
                    if (explanation != null) {
                        ParameterExplanationContentView(
                            explanation = explanation,
                            activeSelectedItem = activeSelectedItem
                        )
                    }
                }
                BallisticPickerSheetViewMode.CUSTOM_INPUT -> {
                    if (customContent != null) {
                        customContent(onDismiss)
                    }
                }
                BallisticPickerSheetViewMode.WHEEL_PICKER -> {
                    if (wheelEntries.isNotEmpty()) {
                        BallisticWheelPicker(
                            items = wheelEntries,
                            initialSelectedIndex = draftIndex,
                            onSelectedIndexChanged = { newIndex -> draftIndex = newIndex },
                            onItemClick = { index -> commitSelectionAtIndex(index) },
                            itemLabel = { entry ->
                                when (entry) {
                                    is BallisticPickerWheelEntry.Option -> itemLabel(entry.item)
                                    is BallisticPickerWheelEntry.Custom -> entry.label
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
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticPickerBottomSheetLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticPickerBottomSheet(
            title = "Zero Distance",
            items = persistentListOf("100 m", "200 m", "300 m"),
            selectedItem = "100 m",
            itemLabel = { it },
            onOptionSelected = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticPickerBottomSheetDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticPickerBottomSheet(
            title = "Zero Distance",
            items = persistentListOf("100 m", "200 m", "300 m"),
            selectedItem = "100 m",
            itemLabel = { it },
            onOptionSelected = {},
            onDismiss = {}
        )
    }
}
