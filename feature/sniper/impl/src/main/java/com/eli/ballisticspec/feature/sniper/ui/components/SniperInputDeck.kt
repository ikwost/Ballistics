package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.WindReferenceMode
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

enum class SniperInputTab {
    RANGE, WIND
}

@Composable
fun SniperInputDeck(
    activeTab: SniperInputTab,
    onTabSelected: (SniperInputTab) -> Unit,
    uiState: SniperUiState,
    isMetric: Boolean,
    targetDistM: Float,
    targetDistDisplay: Int,
    targetDistYards: Int,
    unitSymbol: String,
    onAction: (SniperUiAction) -> Unit,
    onOpenRangeInputSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp)
            ) {
                SegmentedButton(
                    selected = activeTab == SniperInputTab.RANGE,
                    onClick = { onTabSelected(SniperInputTab.RANGE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {}
                ) {
                    Text(
                        text = stringResource(R.string.sniper_target_range_tab),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                SegmentedButton(
                    selected = activeTab == SniperInputTab.WIND,
                    onClick = { onTabSelected(SniperInputTab.WIND) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {}
                ) {
                    Text(
                        text = stringResource(R.string.sniper_wind_environment_tab),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

        // Dynamic content box for Range or Wind controls
        Box(modifier = Modifier.fillMaxWidth()) {
            if (activeTab == SniperInputTab.RANGE) {
                EngagementRangeCard(
                    targetDistM = targetDistM,
                    targetDistDisplay = targetDistDisplay,
                    targetDistYards = targetDistYards,
                    unitSymbol = unitSymbol,
                    isMetric = isMetric,
                    onUpdateDistance = { onAction(SniperUiAction.UpdateDistance(it)) },
                    onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
                    onOpenDirectInput = onOpenRangeInputSheet,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                WindRoseDial(
                    windBracket = uiState.windBracket,
                    windSpeedUnit = uiState.windSpeedUnit,
                    windReferenceMode = uiState.windReferenceMode,
                    isWindDirectionLocked = uiState.isWindDirectionLocked,
                    aerodynamicJumpMil = uiState.aerodynamicJumpMil,
                    onToggleReferenceMode = {
                        val next = if (uiState.windReferenceMode == WindReferenceMode.DIRECTION_OF_FIRE) {
                            WindReferenceMode.COMPASS_NORTH
                        } else {
                            WindReferenceMode.DIRECTION_OF_FIRE
                        }
                        onAction(SniperUiAction.SetWindReferenceMode(next))
                    },
                    onToggleWindLock = { onAction(SniperUiAction.SetWindDirectionLocked(it)) },
                    onWindDirectionChanged = { onAction(SniperUiAction.UpdateWindDirection(it)) },
                    onWindSpeedChanged = { avg, gust ->
                        onAction(SniperUiAction.UpdateWindSpeed(averageMps = avg, gustMps = gust))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
}
