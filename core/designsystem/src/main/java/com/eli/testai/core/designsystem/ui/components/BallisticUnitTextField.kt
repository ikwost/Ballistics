package com.eli.testai.core.designsystem.ui.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

/**
 * A highly abstracted text field that internally manages the String state while
 * securely syncing with a canonical Float value (typically metric).
 * This eliminates synchronization bugs where validation rules update before 
 * the text string has been properly converted to the new unit system.
 */
@Composable
fun BallisticUnitTextField(
    canonicalValue: Float,
    onCanonicalValueChange: (Float) -> Unit,
    isMetric: Boolean,
    metricUnitBadge: String,
    imperialUnitBadge: String,
    metricToImperial: (Float) -> Float,
    imperialToMetric: (Float) -> Float,
    formatDisplay: (Float) -> String,
    validateDisplay: (String, Float?, Boolean) -> String?,
    externalResetKey: Any? = null,
    modifier: Modifier = Modifier,
    label: String? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    // The raw text displayed in the text field
    var textInput by remember { mutableStateOf("") }
    
    // Tracking state to distinguish between user typing and external data changes
    var lastEmittedCanonical by remember { mutableStateOf<Float?>(null) }
    var lastIsMetric by remember { mutableStateOf(isMetric) }
    var lastResetKey by remember { mutableStateOf(externalResetKey) }

    // Synchronously sync external changes to internal text state
    // By using a remember block keyed to our dependencies, it evaluates immediately during recomposition.
    remember(canonicalValue, isMetric, externalResetKey) {
        val externalValueChanged = canonicalValue != lastEmittedCanonical
        val metricChanged = isMetric != lastIsMetric
        val resetKeyChanged = externalResetKey != lastResetKey
        
        // If the data changed from outside, or unit changed, force an overwrite of the text field
        if (externalValueChanged || metricChanged || resetKeyChanged) {
            val displayVal = if (isMetric) canonicalValue else metricToImperial(canonicalValue)
            textInput = formatDisplay(displayVal)
            
            lastEmittedCanonical = canonicalValue
            lastIsMetric = isMetric
            lastResetKey = externalResetKey
        }
        true
    }

    // Validation always uses the synchronously updated textInput and isMetric
    val errorText = remember(textInput, isMetric) {
        val sanitized = textInput.trim().replace(',', '.')
        val parsed = sanitized.toFloatOrNull()
        validateDisplay(textInput, parsed, isMetric)
    }

    BallisticSpecTextField(
        value = textInput,
        onValueChange = { input ->
            textInput = input
            val sanitized = input.trim().replace(',', '.')
            val parsed = sanitized.toFloatOrNull()
            if (parsed != null && !parsed.isNaN() && !parsed.isInfinite()) {
                val canonical = if (isMetric) parsed else imperialToMetric(parsed)
                // Record what we emitted so we know NOT to overwrite the text field if the ViewModel
                // just echoes this value back during the next recomposition.
                lastEmittedCanonical = canonical
                onCanonicalValueChange(canonical)
            }
        },
        modifier = modifier,
        label = label,
        unitBadge = if (isMetric) metricUnitBadge else imperialUnitBadge,
        errorText = errorText,
        isNumericOnly = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
        keyboardActions = keyboardActions
    )
}
