package com.eli.ballisticspec.core.designsystem.ui.components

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.modifier.shakeOnError
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme

/**
 * VisualTransformation that appends the unit seamlessly to the typed value,
 * matching the inline presentation of read-only picker fields (Type 2).
 */
class UnitSuffixVisualTransformation(private val unit: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        if (text.isEmpty() || unit.isBlank()) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val prefixSpace = if (unit.startsWith(" ") || unit.startsWith("\"") || unit.startsWith("°") || unit.startsWith("'")) "" else " "
        val transformed = AnnotatedString(text.text + prefixSpace + unit)

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return offset.coerceIn(0, text.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                return offset.coerceIn(0, text.length)
            }
        }
        return TransformedText(transformed, offsetMapping)
    }
}

/**
 * Tactical text field composable with inline visual unit formatting matching Type 2 pickers,
 * real-time range validation indicator, clear button, and focus outline glow.
 */
@Composable
fun BallisticSpecTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    textFieldModifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    unit: String? = null,
    suffix: String? = null,
    unitBadge: String? = null,
    onUnitBadgeClick: (() -> Unit)? = null,
    counterText: String? = null,
    showClearButton: Boolean = true,
    leadingIcon: ImageVector? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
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
    visualTransformation: VisualTransformation? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(
        keyboardType = if (isNumericOnly) {
            if (allowDecimals) KeyboardType.Decimal else KeyboardType.Number
        } else KeyboardType.Text,
        imeAction = ImeAction.Done
    ),
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val focusManager = LocalFocusManager.current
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
            val normalized = newValue.replace(',', '.')
            val filtered = if (allowDecimals) {
                normalized.filter { it.isDigit() || it == '.' || it == '-' }
            } else {
                normalized.filter { it.isDigit() || it == '-' }
            }
            onValueChange(filtered)
        } else {
            onValueChange(newValue)
        }
    }

    val effectiveUnit = unit ?: suffix ?: unitBadge
    val effectiveVisualTransformation = visualTransformation ?: remember(effectiveUnit) {
        if (!effectiveUnit.isNullOrBlank()) {
            UnitSuffixVisualTransformation(effectiveUnit)
        } else {
            VisualTransformation.None
        }
    }

    val defaultTrailingContent: (@Composable () -> Unit)? = if (
        (showClearButton && value.isNotEmpty() && enabled && !readOnly) ||
        isValid == true || isErrorState
    ) {
        {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Clear 'X' button
                if (showClearButton && value.isNotEmpty() && enabled && !readOnly) {
                    IconButton(
                        onClick = { handleValueChange("") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = BallisticIcons.Close,
                            contentDescription = stringResource(R.string.cd_clear_text),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }

                // Validation Status Badge
                if (isValid == true && effectiveErrorText.isNullOrBlank()) {
                    Icon(
                        imageVector = BallisticIcons.CheckCircle,
                        contentDescription = stringResource(R.string.cd_valid_input),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                } else if (isErrorState) {
                    Icon(
                        imageVector = BallisticIcons.Warning,
                        contentDescription = stringResource(R.string.cd_out_of_range),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }
        }
    } else null

    val effectiveTrailingIcon = trailingIcon ?: defaultTrailingContent

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shakeOnError(trigger = if (isErrorState) effectiveErrorText else null)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = handleValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .then(textFieldModifier),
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
            visualTransformation = effectiveVisualTransformation,
            trailingIcon = effectiveTrailingIcon,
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
            shape = MaterialTheme.shapes.small,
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
    BallisticSpecTheme(darkTheme = false) {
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
    BallisticSpecTheme(darkTheme = true) {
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
