package com.eli.testai.ui.target.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.eli.testai.ui.components.BallisticDropdownChip
import com.eli.testai.ui.components.picker.BallisticPickerBottomSheet
import com.eli.testai.ui.components.picker.ParameterExplanation

@Composable
fun <T> BallisticParameterDropdownChip(
    label: String,
    selectedValueText: String,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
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

    BallisticDropdownChip(
        label = label,
        value = selectedValueText,
        onClick = { showSheet = true },
        modifier = modifier
    )

    if (showSheet) {
        val inputLabel = customInputLabel
        val currentValue = customCurrentValue
        val applyCustom = onApplyCustom
        val validateCustom = customValidate

        val hasCustomInput = inputLabel != null && currentValue != null && applyCustom != null && validateCustom != null

        BallisticPickerBottomSheet(
            title = label,
            items = options,
            selectedItem = options.firstOrNull() ?: options[0],
            itemLabel = optionLabel,
            onOptionSelected = onOptionSelected,
            onDismiss = { showSheet = false },
            onCustomClicked = if (hasCustomInput) null else onCustomClicked,
            customOptionLabel = customOptionLabel,
            customContent = if (hasCustomInput) {
                { onDismissSheet ->
                    CustomValueInputContent(
                        label = inputLabel,
                        currentValue = currentValue,
                        onDismiss = onDismissSheet,
                        onApply = applyCustom,
                        validate = validateCustom,
                        keyboardType = customKeyboardType
                    )
                }
            } else null,
            explanation = explanation
        )
    }
}
