package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlin.math.abs

/**
 * Continuous range slider with live value callout badge and debounced milestone haptic feedback.
 */
@Composable
fun BallisticSpecSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
    steps: Int = 0,
    unit: String? = null,
    valueFormatter: (Float) -> String = { "%.1f".format(it) }
) {
    val haptic = LocalHapticFeedback.current
    var lastHapticTime by remember { mutableLongStateOf(0L) }
    var lastHapticValue by remember { mutableFloatStateOf(value) }

    val milestoneStep = remember(valueRange, steps) {
        if (steps > 0) {
            (valueRange.endInclusive - valueRange.start) / (steps + 1)
        } else {
            val totalSpan = valueRange.endInclusive - valueRange.start
            when {
                totalSpan >= 500f -> 50f
                totalSpan >= 100f -> 10f
                totalSpan >= 10f -> 1f
                else -> totalSpan / 10f
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = valueFormatter(value),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (!unit.isNullOrBlank()) {
                    Text(
                        text = " $unit",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Slider(
            value = value,
            onValueChange = { newValue ->
                val now = System.currentTimeMillis()
                val delta = abs(newValue - lastHapticValue)
                if (delta >= milestoneStep && (now - lastHapticTime) >= 60L) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    lastHapticTime = now
                    lastHapticValue = newValue
                }
                onValueChange(newValue)
            },
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecSliderLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        Column(modifier = Modifier.padding(16.dp)) {
            BallisticSpecSlider(
                value = 300f,
                onValueChange = {},
                label = "Target Distance",
                valueRange = 50f..1000f,
                unit = "m"
            )
        }
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecSliderDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        Column(modifier = Modifier.padding(16.dp)) {
            BallisticSpecSlider(
                value = 300f,
                onValueChange = {},
                label = "Target Distance",
                valueRange = 50f..1000f,
                unit = "m"
            )
        }
    }
}
