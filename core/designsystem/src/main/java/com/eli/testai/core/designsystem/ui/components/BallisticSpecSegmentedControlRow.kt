package com.eli.testai.core.designsystem.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme

/**
 * Labeled settings row presenting option choices as an animated segmented pill control.
 */
@Composable
fun <T> BallisticSpecSegmentedControlRow(
    label: String,
    selectedText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        val selectedIndex = options.indexOfFirst { optionLabel(it) == selectedText }.coerceAtLeast(0)
        BallisticSpecSegmentedControl(
            items = options.map { optionLabel(it) },
            selectedIndex = selectedIndex,
            onItemSelected = { idx ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOptionSelected(options[idx])
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSpecSegmentedControlRowLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticSpecSegmentedControlRow(
            label = "Distance Unit",
            selectedText = "Yards (yd)",
            options = listOf("Yards (yd)", "Meters (m)"),
            optionLabel = { it },
            onOptionSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecSegmentedControlRowDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticSpecSegmentedControlRow(
            label = "Distance Unit",
            selectedText = "Yards (yd)",
            options = listOf("Yards (yd)", "Meters (m)"),
            optionLabel = { it },
            onOptionSelected = {}
        )
    }
}
