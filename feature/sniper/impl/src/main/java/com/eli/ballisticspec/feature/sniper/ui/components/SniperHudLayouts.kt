package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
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
                energyUnit = uiState.energyUnit,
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
                windSpeedUnit = uiState.windSpeedUnit,
                windReferenceMode = uiState.windReferenceMode,
                isWindDirectionLocked = uiState.isWindDirectionLocked,
                aerodynamicJumpMil = uiState.aerodynamicJumpMil,
                onToggleReferenceMode = {
                    val next = if (uiState.windReferenceMode == com.eli.ballisticspec.feature.sniper.ui.WindReferenceMode.DIRECTION_OF_FIRE) {
                        com.eli.ballisticspec.feature.sniper.ui.WindReferenceMode.COMPASS_NORTH
                    } else {
                        com.eli.ballisticspec.feature.sniper.ui.WindReferenceMode.DIRECTION_OF_FIRE
                    }
                    onAction(SniperUiAction.SetWindReferenceMode(next))
                },
                onToggleWindLock = { onAction(SniperUiAction.SetWindDirectionLocked(it)) },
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

            Box(modifier = Modifier.fillMaxWidth().height(350.dp)) {
                ReticleScopeOrCardContent(
                    uiState = uiState,
                    isMetric = isMetric,
                    onAction = onAction,
                    onOpenReticlePicker = onOpenReticlePicker,
                    modifier = Modifier.fillMaxSize()
                )
            }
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
    var activeInputTab by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(SniperInputTab.RANGE) }

    TacticalSplitScreenScaffold(
        isViewerExpanded = uiState.isViewerExpanded,
        viewerContent = {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Transonic Warning Banner (Mach 0.9 - 1.2 Destabilization corridor)
                uiState.solution?.let { sol ->
                    TransonicWarningBanner(
                        transonicState = sol.transonicState,
                        mach = sol.remainingVelocityMach,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }

                // Top Controls: Mode Segmented Selector + Fullscreen Viewer Toggle
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ModeSegmentedSelector(
                            currentMode = uiState.displayMode,
                            onSelectMode = { onAction(SniperUiAction.SetDisplayMode(it)) }
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = { onAction(SniperUiAction.ToggleViewerExpanded) },
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = if (uiState.isViewerExpanded) com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons.AspectRatio else com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons.ZoomOutMap,
                            contentDescription = if (uiState.isViewerExpanded) "Collapse Viewer" else "Expand Full Screen",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Active Tactical Cockpit Dashboard
                when (uiState.displayMode) {
                    ReticleDisplayMode.RETICLE_VIEW -> {
                        // High-Visibility Hero DOPE Readout (Elevation + Wind + Clicks + TOF/Vel)
                        SniperElevationWindCard(
                            solution = uiState.solution,
                            energyUnit = uiState.energyUnit,
                            isMetric = isMetric,
                            isCompact = true,
                            onTriggerFire = { onAction(SniperUiAction.TriggerShotSimulation) },
                            isSimulatingShot = uiState.isSimulatingShotTof,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )

                        // Large Optical Scope Reticle View (Prominent, High-Detail Aim)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (uiState.isViewerExpanded) 520.dp else 360.dp)
                        ) {
                            ReticleScopeOrCardContent(
                                uiState = uiState,
                                isMetric = isMetric,
                                onAction = onAction,
                                onOpenReticlePicker = onOpenReticlePicker,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    ReticleDisplayMode.LARGE_DIAL_VIEW -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (uiState.isViewerExpanded) 480.dp else 340.dp)
                        ) {
                            SniperLargeTurretDialView(
                                solution = uiState.solution,
                                isMetric = isMetric,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    ReticleDisplayMode.RANGE_CARD_VIEW -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (uiState.isViewerExpanded) 520.dp else 360.dp)
                        ) {
                            MultiTargetRangeCardView(
                                targets = uiState.rangeCardTargets,
                                activeTargetId = uiState.activeTargetId,
                                isMetric = isMetric,
                                onSelectTarget = { targetId: String -> onAction(SniperUiAction.SelectRangeCardTarget(targetId)) },
                                onDeleteTarget = { targetId: String -> onAction(SniperUiAction.DeleteRangeCardTarget(targetId)) },
                                onAddTarget = { name: String, dist: Float, angle: Float ->
                                    onAction(SniperUiAction.AddRangeCardTarget(name, dist, angle))
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        },
        controllerDeckContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Bottom Input Deck (Tactile Controls)
                SniperInputDeck(
                    activeTab = activeInputTab,
                    onTabSelected = { activeInputTab = it },
                    uiState = uiState,
                    isMetric = isMetric,
                    targetDistM = targetDistM,
                    targetDistDisplay = targetDistDisplay,
                    targetDistYards = targetDistYards,
                    unitSymbol = unitSymbol,
                    onAction = onAction,
                    onOpenRangeInputSheet = onOpenRangeInputSheet,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        },
        modifier = modifier
    )
}
