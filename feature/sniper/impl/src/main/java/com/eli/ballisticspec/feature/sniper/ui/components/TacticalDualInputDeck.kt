package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

/**
 * Co-located 50/50 Dual Input Deck in the natural thumb zone.
 * Replaces the legacy mutually-exclusive Range vs Wind tabs.
 */
@Composable
fun TacticalDualInputDeck(
    uiState: SniperUiState,
    isMetric: Boolean,
    targetDistM: Float,
    targetDistDisplay: Int,
    targetDistYards: Int,
    unitSymbol: String,
    onAction: (SniperUiAction) -> Unit,
    onOpenRangeInputSheet: () -> Unit,
    onOpenWindSetupSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TacticalRangeCard(
            targetDistM = targetDistM,
            targetDistDisplay = targetDistDisplay,
            targetDistYards = targetDistYards,
            unitSymbol = unitSymbol,
            isMetric = isMetric,
            onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
            onOpenDirectInput = onOpenRangeInputSheet,
            modifier = Modifier.widthIn(min = 300.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale).weight(1f)
        )

        TacticalWindCard(
            windBracket = uiState.windBracket,
            windSpeedUnit = uiState.windSpeedUnit,
            onAdjustWindSpeedStep = { onAction(SniperUiAction.AdjustWindSpeedStep(it)) },
            onOpenWindSetupSheet = onOpenWindSetupSheet,
            onQuickFlipDirection = { onAction(SniperUiAction.InvertWindDirection) },
            modifier = Modifier.widthIn(min = 300.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale).weight(1f)
        )
    }
}
