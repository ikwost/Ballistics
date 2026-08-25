package com.eli.testai.ui.target.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.core.model.AnalysisMode

@Composable
fun BallisticAnalysisModeSegmentedRow(
    currentMode: AnalysisMode,
    onModeSelected: (AnalysisMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = listOf(
        stringResource(R.string.mode_calibrate),
        stringResource(R.string.mode_aim_point),
        stringResource(R.string.mode_mark_shots)
    )

    val selectedIndex = when (currentMode) {
        AnalysisMode.CALIBRATE_SCALE -> 0
        AnalysisMode.SET_AIM_POINT -> 1
        AnalysisMode.MARK_IMPACTS -> 2
    }

    BallisticSpecSegmentedControl(
        items = modes,
        selectedIndex = selectedIndex,
        onItemSelected = { index ->
            val mode = when (index) {
                0 -> AnalysisMode.CALIBRATE_SCALE
                1 -> AnalysisMode.SET_AIM_POINT
                else -> AnalysisMode.MARK_IMPACTS
            }
            onModeSelected(mode)
        },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticAnalysisModeSegmentedRowLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticAnalysisModeSegmentedRow(
            currentMode = AnalysisMode.MARK_IMPACTS,
            onModeSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticAnalysisModeSegmentedRowDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticAnalysisModeSegmentedRow(
            currentMode = AnalysisMode.MARK_IMPACTS,
            onModeSelected = {}
        )
    }
}

