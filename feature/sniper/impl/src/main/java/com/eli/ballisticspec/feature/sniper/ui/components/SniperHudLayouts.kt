package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import java.util.Locale
import kotlin.math.abs

/**
 * Landscape Chassis Mount Dual-Pane Layout.
 * Left: Stage strip, DOPE card, dual Range/Wind deck (with Wind Rose 1-tap away in sheet), and Fire CTA.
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
    modifier: Modifier = Modifier,
    onOpenWindSetupSheet: () -> Unit = {},
    rangeCardDraft: RangeCardDraft = rememberRangeCardDraft()
) {
    val isSimulationAvailable = isShotSimulationAvailable(uiState)
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (uiState.isViewerExpanded && maxHeight < 480.dp) {
            SniperHudPortraitLayout(
                uiState,
                isMetric,
                targetDistM,
                targetDistDisplay,
                targetDistYards,
                unitSymbol,
                onAction,
                onOpenRangeInputSheet,
                onOpenReticlePicker,
                Modifier.fillMaxSize(),
                onOpenWindSetupSheet,
                rangeCardDraft
            )
            return@BoxWithConstraints
        }
        val showStageStrip = maxHeight >= 440.dp ||
            uiState.rangeCardTargets.isNotEmpty() ||
            uiState.stageTimerSecondsRemaining != null

        Row(
            modifier = Modifier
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
                if (showStageStrip) {
                    UnifiedPrsStageStrip(
                        uiState = uiState,
                        isMetric = isMetric,
                        onAction = onAction
                    )
                }

                TacticalHeroDopeCard(
                    solution = uiState.displaySolution,
                    energyUnit = uiState.energyUnit,
                    isMetric = isMetric,
                    modifier = Modifier.padding(vertical = 4.dp),
                    dialedElevationMil = uiState.dialedElevationMil,
                    dialedWindageMil = uiState.dialedWindageMil
                )

                if (uiState.isViewerExpanded) {
                    ExpandedGlassHudOverlay(
                        targetDistDisplay = targetDistDisplay,
                        unitSymbol = unitSymbol,
                        windSpeedAverageMps = uiState.windBracket.speedAverageMps,
                        windSpeedUnit = uiState.windSpeedUnit,
                        onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
                        onAdjustWindSpeedStep = { onAction(SniperUiAction.AdjustWindSpeedStep(it)) },
                        onCollapse = { onAction(SniperUiAction.SetViewerExpanded(false)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        isMetric = isMetric,
                        onTriggerFire = { onAction(SniperUiAction.TriggerShotSimulation) },
                        isSimulatingShot = uiState.isSimulatingShotTof,
                        flightTimeSeconds = uiState.displaySolution?.flightTimeSeconds,
                        isSimulationAvailable = isSimulationAvailable,
                        solution = null,
                        onOpenRangeInputSheet = onOpenRangeInputSheet,
                        onOpenWindSetupSheet = onOpenWindSetupSheet
                    )
                } else {
                    TacticalDualInputDeck(
                        uiState = uiState,
                        isMetric = isMetric,
                        targetDistM = targetDistM,
                        targetDistDisplay = targetDistDisplay,
                        targetDistYards = targetDistYards,
                        unitSymbol = unitSymbol,
                        onAction = onAction,
                        onOpenRangeInputSheet = onOpenRangeInputSheet,
                        onOpenWindSetupSheet = onOpenWindSetupSheet,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    TacticalFireEngagementBar(
                        flightTimeSeconds = uiState.displaySolution?.flightTimeSeconds,
                        isSimulatingShot = uiState.isSimulatingShotTof,
                        onTriggerFire = { onAction(SniperUiAction.TriggerShotSimulation) },
                        modifier = Modifier.padding(vertical = 4.dp),
                        isSimulationAvailable = isSimulationAvailable
                    )
                }
            }

            // Right Pane: Active Mode Content (Non-scrollable viewport so reticle gestures never fight scroll)
            Column(
                modifier = Modifier
                    .weight(1.0f)
                    .fillMaxSize()
                    .padding(start = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                uiState.displaySolution?.let { sol ->
                    TransonicWarningBanner(
                        transonicState = sol.transonicState,
                        mach = sol.remainingVelocityMach,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(bottom = 4.dp)
                ) {
                    TacticalOpticContainer(
                        uiState = uiState,
                        isMetric = isMetric,
                        onAction = onAction,
                        onOpenReticlePicker = onOpenReticlePicker,
                        modifier = Modifier.fillMaxSize(),
                        rangeCardDraft = rangeCardDraft
                    )
                }
            }
        }
    }
}

/** Single-pane cockpit with bounded optic content and a reflowing input deck. */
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
    modifier: Modifier = Modifier,
    onOpenWindSetupSheet: () -> Unit = {},
    rangeCardDraft: RangeCardDraft = rememberRangeCardDraft(),
    isConstrained: Boolean = false
) {
    val isSimulationAvailable = isShotSimulationAvailable(uiState)
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isShortExpanded = uiState.isViewerExpanded && (maxHeight < 480.dp || (maxHeight < 720.dp && fontScale >= 1.5f))
        val useOuterScroll = (isConstrained && !uiState.isViewerExpanded) || isShortExpanded
        val isBoundedViewer = !useOuterScroll

        TacticalSplitScreenScaffold(
            isViewerExpanded = uiState.isViewerExpanded,
            isConstrained = isConstrained,
            forceScrollViewer = isShortExpanded,
            stickyDopeContent = {
                uiState.displaySolution?.let { sol ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Elevation Hold & Dial
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "▲ ${"%.1f".format(Locale.US, abs(sol.activeElevationAngle))} ${sol.angularUnit.name}",
                                    style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "(${abs(sol.dialClicksElevation)} clk)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Wind Hold & Dial
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val windDir = if (sol.activeWindageAvgAngle >= 0f) "◄" else "►"
                                Text(
                                    text = "$windDir ${"%.1f".format(Locale.US, abs(sol.activeWindageAvgAngle))} ${sol.angularUnit.name}",
                                    style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "(${abs(sol.dialClicksWindageAvg)} clk)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // TOF
                            Text(
                                text = "${"%.2f".format(Locale.US, sol.flightTimeSeconds)}s",
                                style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            },
            viewerContent = {
                val viewerColumnModifier = if (isBoundedViewer) {
                    Modifier.fillMaxSize().padding(horizontal = 8.dp)
                } else {
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                }
                Column(viewerColumnModifier) {
                    if (!uiState.isViewerExpanded) {
                        uiState.displaySolution?.let { sol ->
                            TransonicWarningBanner(sol.transonicState, sol.remainingVelocityMach)
                        }
                        TacticalHeroDopeCard(
                            solution = uiState.displaySolution,
                            isMetric = isMetric,
                            modifier = Modifier.padding(vertical = 4.dp),
                            energyUnit = uiState.energyUnit,
                            dialedElevationMil = uiState.dialedElevationMil,
                            dialedWindageMil = uiState.dialedWindageMil
                        )
                    }
                    val viewportModifier = if (isBoundedViewer) {
                        Modifier.fillMaxWidth().weight(1f)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    TacticalOpticContainer(
                        uiState = uiState,
                        isMetric = isMetric,
                        onAction = onAction,
                        onOpenReticlePicker = onOpenReticlePicker,
                        modifier = viewportModifier,
                        rangeCardDraft = rangeCardDraft,
                        isBoundedHeight = isBoundedViewer
                    )
                    if (uiState.isViewerExpanded) {
                        ExpandedGlassHudOverlay(
                            targetDistDisplay = targetDistDisplay,
                            unitSymbol = unitSymbol,
                            windSpeedAverageMps = uiState.windBracket.speedAverageMps,
                            windSpeedUnit = uiState.windSpeedUnit,
                            onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
                            onAdjustWindSpeedStep = { onAction(SniperUiAction.AdjustWindSpeedStep(it)) },
                            onCollapse = { onAction(SniperUiAction.SetViewerExpanded(false)) },
                            modifier = Modifier.fillMaxWidth(),
                            isMetric = isMetric,
                            onTriggerFire = { onAction(SniperUiAction.TriggerShotSimulation) },
                            isSimulatingShot = uiState.isSimulatingShotTof,
                            flightTimeSeconds = uiState.displaySolution?.flightTimeSeconds,
                            isSimulationAvailable = isSimulationAvailable,
                            solution = uiState.displaySolution,
                            onOpenRangeInputSheet = onOpenRangeInputSheet,
                            onOpenWindSetupSheet = onOpenWindSetupSheet
                        )
                    }
                }
            },
            controllerDeckContent = {
                Column(
                    Modifier.fillMaxWidth().padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TacticalDualInputDeck(
                        uiState, isMetric, targetDistM, targetDistDisplay, targetDistYards,
                        unitSymbol, onAction, onOpenRangeInputSheet, onOpenWindSetupSheet
                    )
                    TacticalFireEngagementBar(
                        flightTimeSeconds = uiState.displaySolution?.flightTimeSeconds,
                        isSimulatingShot = uiState.isSimulatingShotTof,
                        onTriggerFire = { onAction(SniperUiAction.TriggerShotSimulation) },
                        isSimulationAvailable = isSimulationAvailable
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun isShotSimulationAvailable(uiState: SniperUiState): Boolean =
    uiState.displaySolution != null && !uiState.isCalculatingSolution
