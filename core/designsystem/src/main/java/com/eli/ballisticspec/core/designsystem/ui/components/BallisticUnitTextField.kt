package com.eli.ballisticspec.core.designsystem.ui.components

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
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticUnitFieldPresets
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment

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
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    imeAction: ImeAction = ImeAction.Done
) {
    val initialDisplayVal = if (isMetric) canonicalValue else metricToImperial(canonicalValue)
    // The raw text displayed in the text field initialized with formatted canonical value
    var textInput by remember(externalResetKey) { mutableStateOf(formatDisplay(initialDisplayVal)) }
    
    // Tracking state to distinguish between user typing and external data changes
    var lastEmittedCanonical by remember(externalResetKey) { mutableStateOf<Float?>(canonicalValue) }
    var lastObservedCanonical by remember(externalResetKey) { mutableStateOf(canonicalValue) }
    var lastIsMetric by remember(externalResetKey) { mutableStateOf(isMetric) }

    // Synchronously sync external changes to internal text state when unit changes or canonical value is externally updated
    if (isMetric != lastIsMetric) {
        lastIsMetric = isMetric
        lastEmittedCanonical = canonicalValue
        lastObservedCanonical = canonicalValue
        val displayVal = if (isMetric) canonicalValue else metricToImperial(canonicalValue)
        textInput = formatDisplay(displayVal)
    } else if (canonicalValue != lastObservedCanonical) {
        lastObservedCanonical = canonicalValue
        // An unchanged incoming value can remain on screen while a calculation is
        // pending. Only a new incoming value can acknowledge or replace the draft.
        if (canonicalValue != lastEmittedCanonical) {
            lastEmittedCanonical = canonicalValue
            val displayVal = if (isMetric) canonicalValue else metricToImperial(canonicalValue)
            textInput = formatDisplay(displayVal)
        }
    }

    // Validation always uses the synchronously updated textInput and isMetric
    val errorText = run {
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
                if (!canonical.isFinite()) return@BallisticSpecTextField
                // Record what we emitted so we know NOT to overwrite the text field if the ViewModel
                // just echoes this value back during the next recomposition.
                lastEmittedCanonical = canonical
                onCanonicalValueChange(canonical)
            }
        },
        modifier = modifier,
        label = label,
        unit = if (isMetric) metricUnitBadge else imperialUnitBadge,
        errorText = errorText,
        isNumericOnly = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = imeAction),
        keyboardActions = keyboardActions
    )
}

@BallisticThemePreviews
@Composable
private fun BallisticUnitTextField_DraftRejection_Preview() {
    BallisticPreviewEnvironment(darkTheme = false, fullScreen = false) {
        BallisticUnitTextField(
            canonicalValue = 850f,
            onCanonicalValueChange = {},
            isMetric = true,
            metricUnitBadge = "m/s",
            imperialUnitBadge = "fps",
            metricToImperial = BallisticUnitFieldPresets.velocityMps,
            imperialToMetric = BallisticUnitFieldPresets.velocityFps,
            formatDisplay = BallisticUnitFieldPresets.formatVelocity,
            validateDisplay = BallisticUnitFieldPresets.validatePositive,
            label = "Muzzle Velocity"
        )
    }
}
