package com.eli.ballisticspec.core.ui.components.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.theme.TestAiTheme

/**
 * Custom numerical input content for in-sheet embedding or standalone BottomSheet usage.
 * Features real-time reactive validation, numeric pre-filling, locale comma replacement,
 * and NaN/Infinity guards.
 */
@Composable
fun CustomValueInputContent(
    label: String,
    currentValue: String,
    onDismiss: () -> Unit,
    onApply: (Float) -> Unit,
    validate: (Float) -> String?,
    keyboardType: KeyboardType = KeyboardType.Number
) {
    val haptic = LocalHapticFeedback.current
    var inputText by remember { mutableStateOf(currentValue) }

    val errInvalid = stringResource(R.string.err_invalid_number)

    val (parsedValue, errorMessage) = remember(inputText, errInvalid) {
        val sanitized = inputText.trim().replace(',', '.')
        val parsed = sanitized.toFloatOrNull()
        when {
            inputText.isBlank() -> null to null
            parsed == null -> null to errInvalid
            parsed.isNaN() || parsed.isInfinite() -> null to errInvalid
            else -> {
                val err = validate(parsed)
                if (err != null) null to err else parsed to null
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        BallisticSpecTextField(
            value = inputText,
            onValueChange = { inputText = it },
            label = label,
            errorText = errorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDismiss()
            }) {
                Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            BallisticSpecButton(
                onClick = {
                    if (parsedValue != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onApply(parsedValue)
                        onDismiss()
                    }
                },
                text = stringResource(R.string.btn_apply),
                enabled = parsedValue != null,
                variant = BallisticSpecButtonVariant.PRIMARY
            )
        }
    }
}

/**
 * Reusable Material 3 Modal BottomSheet for custom parameter inputs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BallisticCustomValueBottomSheet(
    title: String,
    label: String,
    currentValue: String,
    onDismiss: () -> Unit,
    onApply: (Float) -> Unit,
    validate: (Float) -> String?,
    keyboardType: KeyboardType = KeyboardType.Number
) {
    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = title
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            CustomValueInputContent(
                label = label,
                currentValue = currentValue,
                onDismiss = onDismiss,
                onApply = onApply,
                validate = validate,
                keyboardType = keyboardType
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticCustomValueBottomSheetLightPreview() {
    TestAiTheme(darkTheme = false) {
        CustomValueInputContent(
            label = "Custom Distance",
            currentValue = "100.0",
            onDismiss = {},
            onApply = {},
            validate = { null }
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticCustomValueBottomSheetDarkPreview() {
    TestAiTheme(darkTheme = true) {
        CustomValueInputContent(
            label = "Custom Distance",
            currentValue = "100.0",
            onDismiss = {},
            onApply = {},
            validate = { null }
        )
    }
}

