package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

@Composable
fun ReticleScopeOrCardContent(
    uiState: SniperUiState,
    isMetric: Boolean,
    onAction: (SniperUiAction) -> Unit,
    onOpenReticlePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState.displayMode) {
        ReticleDisplayMode.RETICLE_VIEW -> {
            androidx.compose.material3.Surface(
                modifier = modifier,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (uiState.selectedReticle != null) {
                        // Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${stringResource(R.string.sniper_mode_reticle)}: ${uiState.selectedReticle.name}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(
                                onClick = onOpenReticlePicker,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text(stringResource(R.string.btn_change), style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                text = "${String.format(java.util.Locale.US, "%.1f", uiState.selectedReticle.currentMagnification)}x",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            ReticleCanvasView(
                                reticle = uiState.selectedReticle,
                                solution = uiState.displaySolution,
                                staleSolution = uiState.staleSolution,
                                illuminationMode = uiState.reticleIlluminationMode,
                                showImpactMarker = uiState.showImpactMarker,
                                showTargetSilhouette = uiState.showTargetSilhouette,
                                targetDistanceMeters = uiState.targetInput.distanceMeters,
                                isSubtensionRangeMode = uiState.isSubtensionRangeMode,
                                dialedElevationMil = uiState.dialedElevationMil,
                                dialedWindageMil = uiState.dialedWindageMil,
                                stageTargets = uiState.stageTargets,
                                activeStageTargetId = uiState.activeStageTargetId,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                                    .clip(CircleShape)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Controls
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            FilterChip(
                                selected = uiState.showImpactMarker,
                                onClick = { onAction(SniperUiAction.ToggleImpactMarker) },
                                label = { Text(stringResource(R.string.sniper_reticle_impact), style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = uiState.showTargetSilhouette,
                                onClick = { onAction(SniperUiAction.ToggleTargetSilhouette) },
                                label = { Text(stringResource(R.string.sniper_reticle_silhouette), style = MaterialTheme.typography.labelSmall) }
                            )
                            val illumText = when (uiState.reticleIlluminationMode) {
                                ReticleIlluminationMode.OFF -> stringResource(R.string.shot_timer_chip_off)
                                ReticleIlluminationMode.RED -> stringResource(R.string.tools_illumination_red)
                                ReticleIlluminationMode.GREEN -> stringResource(R.string.tools_illumination_green)
                            }
                            
                            FilterChip(
                                selected = uiState.reticleIlluminationMode != ReticleIlluminationMode.OFF,
                                onClick = {
                                    val next = when (uiState.reticleIlluminationMode) {
                                        ReticleIlluminationMode.OFF -> ReticleIlluminationMode.RED
                                        ReticleIlluminationMode.RED -> ReticleIlluminationMode.GREEN
                                        ReticleIlluminationMode.GREEN -> ReticleIlluminationMode.OFF
                                    }
                                    onAction(SniperUiAction.CycleReticleIllumination(next))
                                },
                                label = { Text(stringResource(R.string.sniper_reticle_illumination_format, illumText), style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    } else {
                        // Empty State
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Button(onClick = onOpenReticlePicker) {
                                Text(stringResource(R.string.reticle_chooser_title))
                            }
                        }
                    }
                }
            }
        }
        ReticleDisplayMode.LARGE_DIAL_VIEW -> {
            SniperLargeTurretDialView(
                solution = uiState.displaySolution,
                isMetric = isMetric,
                dialedElevationMil = uiState.dialedElevationMil,
                dialedWindageMil = uiState.dialedWindageMil,
                onUpdateDialedTurret = { elev, wind ->
                    onAction(SniperUiAction.UpdateDialedTurret(elev, wind))
                },
                modifier = modifier
                    .padding(vertical = 4.dp)
            )
        }
        ReticleDisplayMode.RANGE_CARD_VIEW -> {
            MultiTargetRangeCardView(
                targets = uiState.rangeCardTargets,
                activeTargetId = uiState.activeTargetId,
                isMetric = isMetric,
                onSelectTarget = { targetId: String -> onAction(SniperUiAction.SelectRangeCardTarget(targetId)) },
                onDeleteTarget = { targetId: String -> onAction(SniperUiAction.DeleteRangeCardTarget(targetId)) },
                onAddTarget = { name: String, dist: Float, angle: Float ->
                    onAction(SniperUiAction.AddRangeCardTarget(name, dist, angle))
                },
                modifier = modifier
                    .padding(vertical = 4.dp)
            )
        }
    }
}
