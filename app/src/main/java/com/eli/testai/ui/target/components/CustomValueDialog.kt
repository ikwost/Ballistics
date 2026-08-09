package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.ui.components.picker.AutoResizeText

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
    var inputText by remember { mutableStateOf(currentValue) }

    val errEmpty = androidx.compose.ui.res.stringResource(com.eli.testai.R.string.err_value_empty)
    val errInvalid = androidx.compose.ui.res.stringResource(com.eli.testai.R.string.err_invalid_number)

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
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End
        ) {
            TextButton(onClick = onDismiss) {
                Text(androidx.compose.ui.res.stringResource(com.eli.testai.R.string.btn_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (parsedValue != null) {
                        onApply(parsedValue)
                        onDismiss()
                    }
                },
                enabled = parsedValue != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(androidx.compose.ui.res.stringResource(com.eli.testai.R.string.btn_apply), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Reusable Material 3 Modal BottomSheet for custom parameter inputs.
 * Replaces the previous AlertDialog to ensure all popup inputs slide up as BottomSheets.
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            AutoResizeText(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                minFontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(16.dp))

            CustomValueInputContent(
                label = label,
                currentValue = currentValue,
                onDismiss = onDismiss,
                onApply = onApply,
                validate = validate,
                keyboardType = keyboardType
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
