package com.eli.ballisticspec.core.designsystem.ui.components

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
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

/**
 * Labeled form / settings row presenting option choices as an animated segmented pill control.
 */
@Composable
fun <T> BallisticSpecSegmentedControlRow(
    label: String,
    selectedOption: T,
    options: ImmutableList<T>,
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
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
        BallisticSpecSegmentedControl(
            items = options,
            selectedIndex = selectedIndex,
            itemLabel = { optionLabel(it) },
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
    BallisticSpecTheme(darkTheme = false) {
        BallisticSpecSegmentedControlRow(
            label = "Distance Unit",
            selectedOption = "Yards (yd)",
            options = persistentListOf("Yards (yd)", "Meters (m)"),
            optionLabel = { it },
            onOptionSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSpecSegmentedControlRowDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticSpecSegmentedControlRow(
            label = "Distance Unit",
            selectedOption = "Yards (yd)",
            options = persistentListOf("Yards (yd)", "Meters (m)"),
            optionLabel = { it },
            onOptionSelected = {}
        )
    }
}
