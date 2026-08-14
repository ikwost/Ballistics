package com.eli.testai.ui.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.ui.components.BallisticSegmentedControl

@Composable
fun <T> SettingRowDropdown(
    label: String,
    selectedText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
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
        BallisticSegmentedControl(
            items = options.map { optionLabel(it) },
            selectedIndex = selectedIndex,
            onItemSelected = { idx -> onOptionSelected(options[idx]) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
