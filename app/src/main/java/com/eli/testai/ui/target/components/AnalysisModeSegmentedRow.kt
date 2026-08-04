package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.ui.target.AnalysisMode

/**
 * M3 Analysis Mode Segmented Buttons Sub-Composable
 */
@Composable
fun AnalysisModeSegmentedRow(
    currentMode: AnalysisMode,
    onModeSelected: (AnalysisMode) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        SegmentedButton(
            selected = currentMode == AnalysisMode.CALIBRATE_SCALE,
            onClick = { onModeSelected(AnalysisMode.CALIBRATE_SCALE) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(stringResource(R.string.mode_calibrate), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }

        SegmentedButton(
            selected = currentMode == AnalysisMode.SET_AIM_POINT,
            onClick = { onModeSelected(AnalysisMode.SET_AIM_POINT) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(stringResource(R.string.mode_aim_point), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }

        SegmentedButton(
            selected = currentMode == AnalysisMode.MARK_IMPACTS,
            onClick = { onModeSelected(AnalysisMode.MARK_IMPACTS) },
            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.error,
                activeContentColor = MaterialTheme.colorScheme.onError,
                inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        ) {
            Text(stringResource(R.string.mode_mark_shots), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}
