package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.eli.testai.ui.components.picker.ParameterExplanation
import com.eli.testai.ui.components.picker.PickerBottomSheet
import com.eli.testai.ui.target.components.CustomValueInputContent

/**
 * Uniform Material 3 Dropdown Field opening the iOS Wheel Picker BottomSheet.
 */
@Composable
fun <T> ParameterDropdownField(
    label: String,
    valueText: String,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    onCustomClicked: (() -> Unit)? = null,
    customOptionLabel: String = "Custom...",
    customInputLabel: String? = null,
    customCurrentValue: String? = null,
    onApplyCustom: ((Float) -> Unit)? = null,
    customValidate: ((Float) -> String?)? = null,
    customKeyboardType: KeyboardType = KeyboardType.Decimal,
    explanation: ParameterExplanation? = null
) {
    var showSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = valueText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { showSheet = true }
        )

        if (showSheet) {
            val inputLabel = customInputLabel
            val currentValue = customCurrentValue
            val applyCustom = onApplyCustom
            val validateCustom = customValidate

            val hasCustomInput = inputLabel != null && currentValue != null && applyCustom != null && validateCustom != null

            PickerBottomSheet(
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
}
