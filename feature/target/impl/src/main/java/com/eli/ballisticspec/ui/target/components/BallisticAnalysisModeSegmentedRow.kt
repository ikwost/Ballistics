package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.AnalysisMode
import kotlinx.collections.immutable.persistentListOf

private val AnalysisModes = persistentListOf(
    AnalysisMode.CALIBRATE_SCALE,
    AnalysisMode.SET_AIM_POINT,
    AnalysisMode.MARK_IMPACTS
)

@Composable
fun BallisticAnalysisModeSegmentedRow(
    currentMode: AnalysisMode,
    onModeSelected: (AnalysisMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex = AnalysisModes.indexOf(currentMode).coerceAtLeast(0)

    BallisticSpecSegmentedControl(
        items = AnalysisModes,
        selectedIndex = selectedIndex,
        itemLabel = { mode ->
            when (mode) {
                AnalysisMode.CALIBRATE_SCALE -> stringResource(R.string.mode_calibrate)
                AnalysisMode.SET_AIM_POINT -> stringResource(R.string.mode_aim_point)
                AnalysisMode.MARK_IMPACTS -> stringResource(R.string.mode_mark_shots)
            }
        },
        onItemSelected = { index ->
            onModeSelected(AnalysisModes[index])
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticAnalysisModeSegmentedRowLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticAnalysisModeSegmentedRow(
            currentMode = AnalysisMode.MARK_IMPACTS,
            onModeSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticAnalysisModeSegmentedRowDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticAnalysisModeSegmentedRow(
            currentMode = AnalysisMode.MARK_IMPACTS,
            onModeSelected = {}
        )
    }
}
