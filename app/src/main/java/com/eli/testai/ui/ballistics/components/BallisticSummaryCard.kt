package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.ui.ballistics.BallisticTableUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BallisticSummaryCard(
    state: BallisticTableUiState.Success,
    modifier: Modifier = Modifier
) {
    val res = state.result
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, alignment = androidx.compose.ui.Alignment.Start),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.widthIn(min = 95.dp)) {
                Text(
                    text = stringResource(R.string.near_zero),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = res.nearZeroDistance?.let { "${it.toInt()} ${state.unitSystem.distanceUnitSymbol}" } ?: "N/A",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(modifier = Modifier.widthIn(min = 95.dp)) {
                Text(
                    text = stringResource(R.string.far_zero),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${res.farZeroDistance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(modifier = Modifier.widthIn(min = 110.dp)) {
                Text(
                    text = stringResource(R.string.peak_apex),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "+${"%.1f".format(res.apexHeightDeviation)} ${state.unitSystem.deviationUnitSymbol} @ ${res.apexDistance.toInt()}${state.unitSystem.distanceUnitSymbol}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
            }
        }
    }
}
