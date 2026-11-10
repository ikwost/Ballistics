package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import java.util.Locale
import kotlin.math.abs

/**
 * Tactical Optic Container housing the central optical targeting aperture,
 * embedded monospace mode switcher tabs, digital electronic cant level,
 * look angle, reticle canvas view, and planetary corrections chip.
 */
@Composable
fun TacticalOpticContainer(
    uiState: SniperUiState,
    isMetric: Boolean,
    onAction: (SniperUiAction) -> Unit,
    onOpenReticlePicker: () -> Unit,
    modifier: Modifier = Modifier,
    rangeCardDraft: RangeCardDraft = rememberRangeCardDraft()
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Viewport Top Control Bar: Mode Tabs + Optical Badges + Fullscreen Toggle
            if (!uiState.isViewerExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Viewport Mode Tabs
                    Row(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val currentMode = uiState.displayMode
                        ModeTabItem(
                            title = stringResource(R.string.sniper_mode_reticle),
                            isSelected = currentMode == ReticleDisplayMode.RETICLE_VIEW,
                            onClick = { onAction(SniperUiAction.SetDisplayMode(ReticleDisplayMode.RETICLE_VIEW)) }
                        )
                        ModeTabItem(
                            title = stringResource(R.string.sniper_mode_turrets),
                            isSelected = currentMode == ReticleDisplayMode.LARGE_DIAL_VIEW,
                            onClick = { onAction(SniperUiAction.SetDisplayMode(ReticleDisplayMode.LARGE_DIAL_VIEW)) }
                        )
                        ModeTabItem(
                            title = stringResource(R.string.sniper_mode_table),
                            isSelected = currentMode == ReticleDisplayMode.RANGE_CARD_VIEW,
                            onClick = { onAction(SniperUiAction.SetDisplayMode(ReticleDisplayMode.RANGE_CARD_VIEW)) }
                        )
                    }

                    // Optical Status Badges: Zoom & Digital Bubble Cant Level
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val mag = uiState.selectedReticle?.currentMagnification ?: uiState.scopeMagnification
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${"%.1f".format(Locale.US, mag)}x",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }

                        // Digital Cant Level Dot
                        val cant = uiState.targetInput.cantAngleDegrees
                        val cantAbs = abs(cant)
                        val cantDotColor = when {
                            cantAbs < 1.0f -> MaterialTheme.colorScheme.primary
                            cantAbs < 3.0f -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(cantDotColor)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${"%.1f".format(Locale.US, cant)}°",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Expand / Collapse Fullscreen Viewport Toggle
                        IconButton(
                            onClick = { onAction(SniperUiAction.ToggleViewerExpanded) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isViewerExpanded) BallisticIcons.AspectRatio else BallisticIcons.ZoomOutMap,
                                contentDescription = stringResource(
                                    if (uiState.isViewerExpanded) R.string.sniper_collapse_viewer_cd else R.string.sniper_expand_viewer_cd
                                ),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Dynamic Central Content
            when (uiState.displayMode) {
                ReticleDisplayMode.RETICLE_VIEW -> {
                    if (uiState.selectedReticle != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .heightIn(min = 120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                // Circular Reticle View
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
                                        .aspectRatio(1f, matchHeightConstraintsFirst = true)
                                        .clip(CircleShape)
                                )
                            }
                        }

                        // Planetary & Gyro Corrections Chip (Unobstructed below Reticle)
                        val activeSol = uiState.displaySolution
                        val coriolis = activeSol?.coriolisHorizontalMil ?: 0f
                        val spin = activeSol?.spinDriftMil ?: 0f
                        val aj = uiState.aerodynamicJumpMil
                        if (abs(coriolis) > 0.01f || abs(spin) > 0.01f || abs(aj) > 0.01f) {
                            Surface(
                                modifier = Modifier
                                    .padding(vertical = 2.dp),
                                shape = RoundedCornerShape(4.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                val corText = "Cor: %+.1f".format(Locale.US, coriolis)
                                val spinText = "Spin: %+.1f".format(Locale.US, spin)
                                val ajText = "AJ: %+.1f MIL".format(Locale.US, aj)
                                Text(
                                    text = "$corText • $spinText • $ajText",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Compact Reticle Micro-Controls Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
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
                            }

                            // Illumination Pills: OFF | RED | GRN
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                    .padding(2.dp)
                                    .selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IllumPill(
                                    label = stringResource(R.string.shot_timer_chip_off),
                                    isSelected = uiState.reticleIlluminationMode == ReticleIlluminationMode.OFF,
                                    activeColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { onAction(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.OFF)) }
                                )
                                IllumPill(
                                    label = stringResource(R.string.tools_illumination_red),
                                    isSelected = uiState.reticleIlluminationMode == ReticleIlluminationMode.RED,
                                    activeColor = MaterialTheme.colorScheme.error,
                                    onClick = { onAction(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.RED)) }
                                )
                                IllumPill(
                                    label = stringResource(R.string.tools_illumination_green),
                                    isSelected = uiState.reticleIlluminationMode == ReticleIlluminationMode.GREEN,
                                    activeColor = MaterialTheme.colorScheme.primary,
                                    onClick = { onAction(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.GREEN)) }
                                )
                            }
                        }
                    } else {
                        // Empty Reticle State
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Button(onClick = onOpenReticlePicker) {
                                Text(stringResource(R.string.reticle_chooser_title))
                            }
                        }
                    }
                }
                ReticleDisplayMode.LARGE_DIAL_VIEW -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SniperLargeTurretDialView(
                            solution = uiState.displaySolution,
                            isMetric = isMetric,
                            dialedElevationMil = uiState.dialedElevationMil,
                            dialedWindageMil = uiState.dialedWindageMil,
                            onUpdateDialedTurret = { elev, wind ->
                                onAction(SniperUiAction.UpdateDialedTurret(elev, wind))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                ReticleDisplayMode.RANGE_CARD_VIEW -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 4.dp)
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
                            modifier = Modifier.fillMaxSize(),
                            draft = rangeCardDraft
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeTabItem(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun IllumPill(
    label: String,
    isSelected: Boolean,
    activeColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = if (isSelected) activeColor.copy(alpha = 0.2f) else androidx.compose.ui.graphics.Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, activeColor) else null,
        modifier = Modifier
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}
