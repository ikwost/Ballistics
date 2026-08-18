package com.eli.testai.core.designsystem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme

/**
 * Tactical text field composable with interactive unit badge chip,
 * real-time range validation indicator, clear button, and focus outline glow.
 */
@Composable
fun BallisticSpecTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    unitBadge: String? = null,
    onUnitBadgeClick: (() -> Unit)? = null,
    counterText: String? = null,
    showClearButton: Boolean = true,
    leadingIcon: ImageVector? = null,
    isValid: Boolean? = null,
    outOfRangeText: String? = null,
    errorText: String? = null,
    isNumericOnly: Boolean = false,
    allowDecimals: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = 1,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        keyboardType = if (isNumericOnly) {
            if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
        } else KeyboardType.Text,
        imeAction = ImeAction.Done
    ),
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val effectiveKeyboardActions = if (keyboardActions == KeyboardActions.Default) {
        KeyboardActions(onDone = { focusManager.clearFocus() })
    } else {
        keyboardActions
    }

    val effectiveErrorText = errorText ?: outOfRangeText
    val isErrorState = !effectiveErrorText.isNullOrBlank() || isValid == false

    val handleValueChange: (String) -> Unit = { newValue ->
        if (isNumericOnly) {
            val filtered = if (allowDecimals) {
                newValue.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
            } else {
                newValue.filter { it.isDigit() || it == '-' }
            }
            onValueChange(filtered)
        } else {
            onValueChange(newValue)
        }
    }

    val hasTrailingContent = (showClearButton && value.isNotEmpty() && enabled && !readOnly) ||
            isValid == true || isErrorState || !unitBadge.isNullOrEmpty()

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = handleValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            readOnly = readOnly,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            interactionSource = interactionSource,
            label = if (label != null) {
                { Text(text = label, style = MaterialTheme.typography.bodyMedium) }
            } else null,
            placeholder = if (placeholder != null) {
                { Text(text = placeholder, style = MaterialTheme.typography.bodyMedium) }
            } else null,
            leadingIcon = if (leadingIcon != null) {
                {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (isFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else null,
            trailingIcon = if (hasTrailingContent) {
                {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Clear 'X' button
                        if (showClearButton && value.isNotEmpty() && enabled && !readOnly) {
                            IconButton(
                                onClick = { handleValueChange("") },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear text",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        // Validation Status Badge
                        if (isValid == true && effectiveErrorText.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Valid Input",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        } else if (isErrorState) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Out of range",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        // Interactive Unit Badge Chip
                        if (!unitBadge.isNullOrEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .then(
                                        if (onUnitBadgeClick != null) {
                                            Modifier.clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onUnitBadgeClick()
                                            }
                                        } else Modifier
                                    )
                            ) {
                                Text(
                                    text = unitBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            } else null,
            supportingText = if ((isErrorState && !effectiveErrorText.isNullOrBlank()) || !counterText.isNullOrEmpty()) {
                {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (isErrorState && !effectiveErrorText.isNullOrBlank()) {
                            Text(
                                text = effectiveErrorText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                        if (!counterText.isNullOrEmpty()) {
                            Text(
                                text = counterText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            } else null,
            isError = isErrorState,
            keyboardOptions = keyboardOptions,
            keyboardActions = effectiveKeyboardActions,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                errorBorderColor = MaterialTheme.colorScheme.error
            )
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecTextFieldLightPreview() {
    TestAiTheme(darkTheme = false) {
        Column(modifier = Modifier.padding(16.dp)) {
            BallisticSpecTextField(
                value = "850.5",
                onValueChange = {},
                label = "Muzzle Velocity",
                unitBadge = "m/s",
                isValid = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            BallisticSpecTextField(
                value = "15000",
                onValueChange = {},
                label = "Muzzle Velocity",
                unitBadge = "m/s",
                outOfRangeText = "Velocity exceeds maximum physical limit (2000 m/s)"
            )
        }
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecTextFieldDarkPreview() {
    TestAiTheme(darkTheme = true) {
        Column(modifier = Modifier.padding(16.dp)) {
            BallisticSpecTextField(
                value = "850.5",
                onValueChange = {},
                label = "Muzzle Velocity",
                unitBadge = "m/s",
                isValid = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            BallisticSpecTextField(
                value = "15000",
                onValueChange = {},
                label = "Muzzle Velocity",
                unitBadge = "m/s",
                outOfRangeText = "Velocity exceeds maximum physical limit (2000 m/s)"
            )
        }
    }
}
