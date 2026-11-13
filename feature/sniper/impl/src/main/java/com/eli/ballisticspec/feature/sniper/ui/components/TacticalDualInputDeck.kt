package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

/**
 * Co-located Dual Input Deck in the natural thumb zone.
 * Stacks vertically on compact phones or large font scales (>= 1.5x) and sits 50/50 side-by-side at >= 560.dp.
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
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (maxWidth < 560.dp || fontScale >= 1.5f) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TacticalRangeCard(
                    targetDistM = targetDistM,
                    targetDistDisplay = targetDistDisplay,
                    targetDistYards = targetDistYards,
                    unitSymbol = unitSymbol,
                    isMetric = isMetric,
                    onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
                    onOpenDirectInput = onOpenRangeInputSheet,
                    modifier = Modifier.fillMaxWidth()
                )
                TacticalWindCard(
                    windBracket = uiState.windBracket,
                    windSpeedUnit = uiState.windSpeedUnit,
                    onAdjustWindSpeedStep = { onAction(SniperUiAction.AdjustWindSpeedStep(it)) },
                    onOpenWindSetupSheet = onOpenWindSetupSheet,
                    onQuickFlipDirection = { onAction(SniperUiAction.InvertWindDirection) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TacticalRangeCard(
                    targetDistM = targetDistM,
                    targetDistDisplay = targetDistDisplay,
                    targetDistYards = targetDistYards,
                    unitSymbol = unitSymbol,
                    isMetric = isMetric,
                    onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
                    onOpenDirectInput = onOpenRangeInputSheet,
                    modifier = Modifier.weight(1f)
                )
                TacticalWindCard(
                    windBracket = uiState.windBracket,
                    windSpeedUnit = uiState.windSpeedUnit,
                    onAdjustWindSpeedStep = { onAction(SniperUiAction.AdjustWindSpeedStep(it)) },
                    onOpenWindSetupSheet = onOpenWindSetupSheet,
                    onQuickFlipDirection = { onAction(SniperUiAction.InvertWindDirection) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
