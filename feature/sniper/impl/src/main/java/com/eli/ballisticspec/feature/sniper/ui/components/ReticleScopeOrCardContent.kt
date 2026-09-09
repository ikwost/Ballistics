package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

/**
 * Content Router for active sniper mode (Reticle View / Turret Dials / Range Card).
 */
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
            if (uiState.selectedReticle != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onOpenReticlePicker() }
                        ) {
                            Text(
                                text = "Reticle: ${uiState.selectedReticle.name}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Change Reticle",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${"%.1f".format(uiState.scopeMagnification)}x zoom",
                            style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = uiState.showImpactMarker,
                            onClick = { onAction(SniperUiAction.ToggleImpactMarker) },
                            label = { Text("Impact Point", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = uiState.showTargetSilhouette,
                            onClick = { onAction(SniperUiAction.ToggleTargetSilhouette) },
                            label = { Text("Target Silhouette", style = MaterialTheme.typography.labelSmall) }
                        )
                        // 1-Tap Illumination Pill
                        val illumText = when (uiState.reticleIlluminationMode) {
                            ReticleIlluminationMode.OFF -> "Illum: Off"
                            ReticleIlluminationMode.RED -> "Illum: Red"
                            ReticleIlluminationMode.GREEN -> "Illum: Green"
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
                            label = { Text(illumText, style = MaterialTheme.typography.labelSmall) }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        val canvasSize = (maxWidth * 0.85f).coerceIn(220.dp, 300.dp)
                        ReticleCanvasView(
                            reticle = uiState.selectedReticle,
                            solution = uiState.solution,
                            illuminationMode = uiState.reticleIlluminationMode,
                            showImpactMarker = uiState.showImpactMarker,
                            showTargetSilhouette = uiState.showTargetSilhouette,
                            targetDistanceMeters = uiState.targetInput.distanceMeters,
                            modifier = Modifier.size(canvasSize)
                        )
                    }
                }
            }
        }
        ReticleDisplayMode.LARGE_DIAL_VIEW -> {
            SniperLargeTurretDialView(
                solution = uiState.solution,
                isMetric = isMetric,
                modifier = modifier.padding(vertical = 4.dp)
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
                modifier = modifier.padding(vertical = 4.dp)
            )
        }
    }
}
