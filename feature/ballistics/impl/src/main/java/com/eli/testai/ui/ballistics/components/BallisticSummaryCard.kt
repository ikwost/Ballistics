package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecCard
import com.eli.testai.core.designsystem.ui.components.BallisticSpecStatCard
import com.eli.testai.core.model.deviationUnitSymbol
import com.eli.testai.core.model.distanceUnitSymbol
import com.eli.testai.ui.ballistics.BallisticTableUiState

@Composable
fun BallisticSummaryCard(
    state: BallisticTableUiState.Success,
    modifier: Modifier = Modifier
) {
    val res = state.result
    BallisticSpecCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BallisticSpecStatCard(
                label = stringResource(R.string.near_zero),
                value = res.nearZeroDistance?.let { "${it.toInt()} ${state.unitSystem.distanceUnitSymbol}" } ?: "N/A",
                modifier = Modifier.weight(1f)
            )

            BallisticSpecStatCard(
                label = stringResource(R.string.far_zero),
                value = "${res.farZeroDistance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                modifier = Modifier.weight(1f)
            )

            BallisticSpecStatCard(
                label = stringResource(R.string.peak_apex),
                value = "+${"%.1f".format(res.apexHeightDeviation)} ${state.unitSystem.deviationUnitSymbol}",
                subtitle = "@ ${res.apexDistance.toInt()}${state.unitSystem.distanceUnitSymbol}",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

