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
import com.eli.testai.core.designsystem.ui.components.BallisticSpecStatCard
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.core.model.UnitConverterUtil
import com.eli.testai.core.model.deviationUnitSymbol
import com.eli.testai.core.model.distanceUnitSymbol
import com.eli.testai.ui.ballistics.BallisticTableUiState

@Composable
fun BallisticSummaryCard(
    state: BallisticTableUiState.Success,
    modifier: Modifier = Modifier
) {
    val res = state.result
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BallisticSpecStatCard(
            label = stringResource(R.string.near_zero),
            value = res.nearZeroDistance?.let { "${UnitConverterUtil.formatWholeOrDecimal(it)} ${state.unitSystem.distanceUnitSymbol}" } ?: "N/A",
            icon = BallisticIcons.Target,
            modifier = Modifier.weight(1f)
        )

        BallisticSpecStatCard(
            label = stringResource(R.string.far_zero),
            value = "${UnitConverterUtil.formatWholeOrDecimal(res.farZeroDistance)} ${state.unitSystem.distanceUnitSymbol}",
            icon = BallisticIcons.Target,
            modifier = Modifier.weight(1f)
        )

        BallisticSpecStatCard(
            label = stringResource(R.string.peak_apex),
            value = "+${"%.1f".format(res.apexHeightDeviation)} ${state.unitSystem.deviationUnitSymbol}",
            subtitle = "@ ${UnitConverterUtil.formatWholeOrDecimal(res.apexDistance)}${state.unitSystem.distanceUnitSymbol}",
            icon = BallisticIcons.Analytics,
            modifier = Modifier.weight(1f)
        )
    }
}
