package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDropdownChip
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Dropdown selector chip integrating BallisticSpecDropdownChip with BallisticPickerBottomSheet and custom value inputs.
 * Promoted to :core:ui for multi-feature reuse.
 */
@Composable
fun <T> BallisticParameterDropdownChip(
    label: String,
    selectedValueText: String,
    options: ImmutableList<T>,
    optionLabel: @Composable (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    selectedItem: T? = null,
    onCustomClicked: (() -> Unit)? = null,
    customOptionLabel: String? = null,
    customInputLabel: String? = null,
    customCurrentValue: String? = null,
    onApplyCustom: ((Float) -> Unit)? = null,
    customValidate: ((Float) -> String?)? = null,
    customKeyboardType: KeyboardType = KeyboardType.Decimal,
    explanation: ParameterExplanation? = null
) {
    var showSheet by remember { mutableStateOf(false) }

    BallisticSpecDropdownChip(
        label = label,
        value = selectedValueText,
        onClick = { showSheet = true },
        modifier = modifier
    )

    if (showSheet && options.isNotEmpty()) {
        val hasCustomInput = customInputLabel != null && customCurrentValue != null && onApplyCustom != null && customValidate != null
        val activeSelectedItem = selectedItem ?: options.firstOrNull() ?: options[0]

        BallisticPickerBottomSheet(
            title = label,
            items = options,
            selectedItem = activeSelectedItem,
            itemLabel = optionLabel,
            onOptionSelected = onOptionSelected,
            onDismiss = { showSheet = false },
            onCustomClicked = if (hasCustomInput) null else onCustomClicked,
            customOptionLabel = customOptionLabel,
            customContent = if (hasCustomInput) {
                { onDismissSheet ->
                    CustomValueInputContent(
                        label = customInputLabel,
                        currentValue = customCurrentValue,
                        onDismiss = onDismissSheet,
                        onApply = onApplyCustom,
                        validate = customValidate,
                        keyboardType = customKeyboardType
                    )
                }
            } else null,
            explanation = explanation
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticParameterDropdownChipLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticParameterDropdownChip(
            label = "Distance",
            selectedValueText = "100.0 yd",
            options = persistentListOf("100.0 yd", "200.0 yd", "300.0 yd"),
            optionLabel = { it },
            onOptionSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticParameterDropdownChipDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticParameterDropdownChip(
            label = "Distance",
            selectedValueText = "100.0 yd",
            options = persistentListOf("100.0 yd", "200.0 yd", "300.0 yd"),
            optionLabel = { it },
            onOptionSelected = {}
        )
    }
}
