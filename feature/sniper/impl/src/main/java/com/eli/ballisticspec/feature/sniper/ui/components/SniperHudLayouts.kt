package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

/**
 * Landscape Chassis Mount Dual-Pane Layout.
 * Left: DOPE card, engagement distance, wind rose.
 * Right: Transonic warning, mode switcher, and active mode content.
 */
@Composable
fun SniperHudLandscapeLayout(
    uiState: SniperUiState,
    isMetric: Boolean,
    targetDistM: Float,
    targetDistDisplay: Int,
    targetDistYards: Int,
    unitSymbol: String,
    onAction: (SniperUiAction) -> Unit,
    onOpenRangeInputSheet: () -> Unit,
    onOpenReticlePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        // Left Pane: Controls and DOPE Readout
        Column(
            modifier = Modifier
                .weight(1.1f)
                .verticalScroll(rememberScrollState())
                .padding(end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SniperElevationWindCard(
                solution = uiState.solution,
                isMetric = isMetric,
                onTriggerFire = { onAction(SniperUiAction.TriggerShotSimulation) },
                isSimulatingShot = uiState.isSimulatingShotTof,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            EngagementRangeCard(
                targetDistM = targetDistM,
                targetDistDisplay = targetDistDisplay,
                targetDistYards = targetDistYards,
                unitSymbol = unitSymbol,
                isMetric = isMetric,
                onUpdateDistance = { onAction(SniperUiAction.UpdateDistance(it)) },
                onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
                onOpenDirectInput = onOpenRangeInputSheet,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            WindRoseDial(
                windBracket = uiState.windBracket,
                isMetric = isMetric,
                onWindDirectionChanged = { onAction(SniperUiAction.UpdateWindDirection(it)) },
                onWindSpeedChanged = { avg, gust ->
                    onAction(SniperUiAction.UpdateWindSpeed(averageMps = avg, gustMps = gust))
                },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // Right Pane: Active Mode Content
        Column(
            modifier = Modifier
                .weight(1.0f)
                .verticalScroll(rememberScrollState())
                .padding(start = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            uiState.solution?.let { sol ->
                TransonicWarningBanner(
                    transonicState = sol.transonicState,
                    mach = sol.remainingVelocityMach,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            ModeSegmentedSelector(
                currentMode = uiState.displayMode,
                onSelectMode = { onAction(SniperUiAction.SetDisplayMode(it)) }
            )

            ReticleScopeOrCardContent(
                uiState = uiState,
                isMetric = isMetric,
                onAction = onAction,
                onOpenReticlePicker = onOpenReticlePicker
            )
        }
    }
}

/**
 * Portrait Layout for single-hand or phone viewports.
 * Stacks DOPE card, engagement controls, reticle, and wind dial sequentially.
 */
@Composable
fun SniperHudPortraitLayout(
    uiState: SniperUiState,
    isMetric: Boolean,
    targetDistM: Float,
    targetDistDisplay: Int,
    targetDistYards: Int,
    unitSymbol: String,
    onAction: (SniperUiAction) -> Unit,
    onOpenRangeInputSheet: () -> Unit,
    onOpenReticlePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        uiState.solution?.let { sol ->
            TransonicWarningBanner(
                transonicState = sol.transonicState,
                mach = sol.remainingVelocityMach,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // Hero Elevation & Wind DOPE Card with optional 1-tap FIRE
        SniperElevationWindCard(
            solution = uiState.solution,
            isMetric = isMetric,
            onTriggerFire = { onAction(SniperUiAction.TriggerShotSimulation) },
            isSimulatingShot = uiState.isSimulatingShotTof,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        // Unified Engagement Range Card
        EngagementRangeCard(
            targetDistM = targetDistM,
            targetDistDisplay = targetDistDisplay,
            targetDistYards = targetDistYards,
            unitSymbol = unitSymbol,
            isMetric = isMetric,
            onUpdateDistance = { onAction(SniperUiAction.UpdateDistance(it)) },
            onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
            onOpenDirectInput = onOpenRangeInputSheet,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        // Material 3 Segmented Button Mode Switcher
        ModeSegmentedSelector(
            currentMode = uiState.displayMode,
            onSelectMode = { onAction(SniperUiAction.SetDisplayMode(it)) }
        )

        // Active Content: Reticle View / Turret Cockpit / Range Card
        ReticleScopeOrCardContent(
            uiState = uiState,
            isMetric = isMetric,
            onAction = onAction,
            onOpenReticlePicker = onOpenReticlePicker
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive 360Â° Tactical Wind Rose Dial with integrated speed slider
        WindRoseDial(
            windBracket = uiState.windBracket,
            isMetric = isMetric,
            onWindDirectionChanged = { onAction(SniperUiAction.UpdateWindDirection(it)) },
            onWindSpeedChanged = { avg, gust ->
                onAction(SniperUiAction.UpdateWindSpeed(averageMps = avg, gustMps = gust))
            },
            modifier = Modifier.padding(vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}
