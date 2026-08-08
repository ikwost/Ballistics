package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import com.eli.testai.ui.components.picker.ParameterExplanation
import com.eli.testai.ui.components.picker.PickerBottomSheet

/**
 * Reusable Parameter Dropdown Chip triggering the iOS Wheel Picker BottomSheet.
 * Standardizes parameter label display, selected option preview, and BottomSheet picker launch.
 */
@Composable
fun <T> ParameterDropdownChip(
    label: String,
    selectedValueText: String,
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
    customKeyboardType: KeyboardType = KeyboardType.Number,
    explanation: ParameterExplanation? = null
) {
    var showSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { showSheet = true }
        ) {
            Text(
                text = "$label: ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = selectedValueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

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
