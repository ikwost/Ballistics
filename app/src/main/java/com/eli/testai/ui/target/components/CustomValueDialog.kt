package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType

/**
 * Reusable AlertDialog for typing custom parameter numbers.
 * Provides real-time reactive validation as the user types,
 * disabling the Apply button when invalid, with NaN/Infinity guards,
 * whitespace trimming, locale decimal replacement (comma -> dot), and initial value pre-filling.
 */
@Composable
fun CustomValueDialog(
    title: String,
    label: String,
    currentValue: String,
    onDismiss: () -> Unit,
    onApply: (Float) -> Unit,
    validate: (Float) -> String?,
    keyboardType: KeyboardType = KeyboardType.Number
) {
    var inputText by remember { mutableStateOf(currentValue) }

    val (parsedValue, errorMessage) = remember(inputText) {
        val sanitized = inputText.trim().replace(',', '.')
        val parsed = sanitized.toFloatOrNull()
        when {
            inputText.isBlank() -> null to "Value cannot be empty"
            parsed == null -> null to "Enter a valid number"
            parsed.isNaN() || parsed.isInfinite() -> null to "Enter a valid number"
            else -> {
                val err = validate(parsed)
                if (err != null) null to err else parsed to null
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text(label) },
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                isError = errorMessage != null,
                supportingText = errorMessage?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (parsedValue != null) {
                        onApply(parsedValue)
                        onDismiss()
                    }
                },
                enabled = parsedValue != null
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

