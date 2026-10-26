package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Universal Type 2 tactical text field for selecting parameters via BallisticPickerBottomSheet.
 * Features Material 3 outlined text field styling, automatic RTL-mirrored trailing right arrow,
 * tactile haptic feedback, and comprehensive TalkBack accessibility.
 */
@Composable
fun <T> BallisticSpecPickerField(
    label: String,
    selectedValueText: String,
    options: ImmutableList<T>,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionLabel: @Composable (T) -> String = { it.toString() },
    selectedItem: T? = null,
    onCustomClicked: (() -> Unit)? = null,
    customOptionLabel: String? = null,
    customInputLabel: String? = null,
    customCurrentValue: String? = null,
    onApplyCustom: ((Float) -> Unit)? = null,
    customValidate: ((Float) -> String?)? = null,
    customKeyboardType: KeyboardType = KeyboardType.Decimal,
    explanation: ParameterExplanation? = null,
    errorText: String? = null,
    enabled: Boolean = true
) {
    var showSheet by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    Box(modifier = modifier.fillMaxWidth()) {
        BallisticSpecTextField(
            value = selectedValueText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = label,
            errorText = errorText,
            showClearButton = false,
            trailingIcon = {
                Icon(
                    imageVector = BallisticIcons.ArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (enabled) {
            val semanticsDesc = stringResource(R.string.picker_field_semantics_format, label, selectedValueText)
            val changeActionLabel = stringResource(R.string.cd_change_picker_format, label)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .semantics {
                        role = Role.Button
                        contentDescription = semanticsDesc
                        onClick(label = changeActionLabel) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showSheet = true
                            true
                        }
                    }
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSheet = true
                    }
            )
        }

        if (showSheet && options.isNotEmpty()) {
            val inputLabel = customInputLabel
            val currentValue = customCurrentValue
            val applyCustom = onApplyCustom
            val validateCustom = customValidate

            val hasCustomInput = inputLabel != null && currentValue != null && applyCustom != null && validateCustom != null
            val activeSelected = selectedItem ?: options.firstOrNull() ?: options[0]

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

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecPickerFieldLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticSpecPickerField(
            label = "Ammunition Preset",
            selectedValueText = "5.56 NATO M855 (62gr)",
            options = persistentListOf("5.56 NATO M855", "7.62 NATO M80", ".300 Blackout"),
            onOptionSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecPickerFieldDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticSpecPickerField(
            label = "Ammunition Preset",
            selectedValueText = "5.56 NATO M855 (62gr)",
            options = persistentListOf("5.56 NATO M855", "7.62 NATO M80", ".300 Blackout"),
            onOptionSelected = {}
        )
    }
}
