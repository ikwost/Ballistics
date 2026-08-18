package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.testai.core.ui.components.picker.BallisticPickerBottomSheet
import com.eli.testai.core.ui.components.picker.CustomValueInputContent
import com.eli.testai.core.ui.components.picker.ParameterExplanation

@Composable
fun <T> BallisticParameterDropdownField(
    label: String,
    valueText: String,
    options: List<T>,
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

    Box(modifier = modifier) {
        BallisticSpecTextField(
            value = valueText,
            onValueChange = {},
            readOnly = true,
            label = label,
            modifier = Modifier.fillMaxWidth()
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
            val activeSelected = selectedItem ?: options.firstOrNull()

            if (activeSelected != null && options.isNotEmpty()) {
                BallisticPickerBottomSheet(
                    title = label,
                    items = options,
                    selectedItem = activeSelected,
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
}

