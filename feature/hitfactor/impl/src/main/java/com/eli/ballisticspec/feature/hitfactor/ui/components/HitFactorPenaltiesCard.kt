package com.eli.ballisticspec.feature.hitfactor.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard

@Composable
fun HitFactorPenaltiesCard(
    misses: Int,
    noShoots: Int,
    procedurals: Int,
    onIncrementMisses: () -> Unit,
    onDecrementMisses: () -> Unit,
    onIncrementNoShoots: () -> Unit,
    onDecrementNoShoots: () -> Unit,
    onIncrementProcedurals: () -> Unit,
    onDecrementProcedurals: () -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticSpecCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.shot_timer_hf_penalties_section),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )

            HitCounterRow(
                label = stringResource(R.string.shot_timer_hf_misses),
                count = misses,
                onIncrement = onIncrementMisses,
                onDecrement = onDecrementMisses,
                badgeColor = MaterialTheme.colorScheme.error
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            HitCounterRow(
                label = stringResource(R.string.shot_timer_hf_no_shoots),
                count = noShoots,
                onIncrement = onIncrementNoShoots,
                onDecrement = onDecrementNoShoots,
                badgeColor = MaterialTheme.colorScheme.error
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            HitCounterRow(
                label = stringResource(R.string.shot_timer_hf_procedurals),
                count = procedurals,
                onIncrement = onIncrementProcedurals,
                onDecrement = onDecrementProcedurals,
                badgeColor = MaterialTheme.colorScheme.error
            )
        }
    }
}
