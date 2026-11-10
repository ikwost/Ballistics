package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.WindReferenceMode
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import java.util.Locale
import kotlin.math.abs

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
    modifier: Modifier = Modifier,
    onOpenWindSetupSheet: () -> Unit = {},
    rangeCardDraft: RangeCardDraft = rememberRangeCardDraft()
) {
    if (uiState.isViewerExpanded) {
        SniperHudPortraitLayout(uiState, isMetric, targetDistM, targetDistDisplay, targetDistYards,
            unitSymbol, onAction, onOpenRangeInputSheet, onOpenReticlePicker, modifier, onOpenWindSetupSheet, rangeCardDraft)
        return
    }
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
            CompactPrsStageStrip(
                stageTargets = uiState.stageTargets,
                activeStageTargetId = uiState.activeStageTargetId,
                stageTimerSecondsRemaining = uiState.stageTimerSecondsRemaining,
                isStageTimerRunning = uiState.isStageTimerRunning,
                onSelectStageTarget = { onAction(SniperUiAction.SelectStageTarget(it)) },
                onToggleStageTimer = { onAction(SniperUiAction.ToggleStageTimer) },
                onResetStageTimer = { onAction(SniperUiAction.ResetStageTimer) }
            )

            TacticalHeroDopeCard(
                solution = uiState.displaySolution,
                energyUnit = uiState.energyUnit,
                isMetric = isMetric,
                modifier = Modifier.padding(vertical = 4.dp)
            )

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
                modifier = Modifier.padding(vertical = 4.dp)
            )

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
                modifier = Modifier.padding(vertical = 4.dp)
            )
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
    TacticalSplitScreenScaffold(
        isViewerExpanded = uiState.isViewerExpanded,
        isConstrained = isConstrained,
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
            Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                if (!uiState.isViewerExpanded) {
                    uiState.displaySolution?.let { sol ->
                        TransonicWarningBanner(sol.transonicState, sol.remainingVelocityMach)
                    }
                    TacticalHeroDopeCard(uiState.displaySolution, isMetric,
                        Modifier.padding(vertical = 4.dp), uiState.energyUnit)
                }
                val viewportModifier = Modifier.fillMaxWidth().weight(1f)
                TacticalOpticContainer(uiState, isMetric, onAction, onOpenReticlePicker, viewportModifier, rangeCardDraft)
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
                        flightTimeSeconds = uiState.displaySolution?.flightTimeSeconds
                    )
                }
            }
        },
        controllerDeckContent = {
            Column(Modifier.fillMaxWidth().padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TacticalDualInputDeck(uiState, isMetric, targetDistM, targetDistDisplay, targetDistYards,
                    unitSymbol, onAction, onOpenRangeInputSheet, onOpenWindSetupSheet)
                TacticalFireEngagementBar(uiState.displaySolution?.flightTimeSeconds, uiState.isSimulatingShotTof,
                    { onAction(SniperUiAction.TriggerShotSimulation) })
            }
        },
        modifier = modifier
    )
}
