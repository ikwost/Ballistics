package com.eli.testai.ui.settings.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSelectionRow
import com.eli.testai.core.ui.components.BallisticCalibrationDotStyleIcon
import com.eli.testai.domain.model.CalibrationDotStyle

@Composable
fun DotStyleSelectionRow(
    title: String,
    options: List<CalibrationDotStyle>,
    selectedOption: CalibrationDotStyle,
    onOptionSelected: (CalibrationDotStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticSpecSelectionRow(
        title = title,
        options = options,
        selectedOption = selectedOption,
        onOptionSelected = onOptionSelected,
        optionTitle = { it.displayName },
        renderIcon = { BallisticCalibrationDotStyleIcon(style = it) },
        modifier = modifier
    )
}
