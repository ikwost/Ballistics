package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.core.ui.mapper.displayNameRes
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TacticalOpticContainer(
    uiState: SniperUiState,
    isMetric: Boolean,
    onAction: (SniperUiAction) -> Unit,
    onOpenReticlePicker: () -> Unit,
    modifier: Modifier = Modifier,
    rangeCardDraft: RangeCardDraft = rememberRangeCardDraft(),
    isBoundedHeight: Boolean = true
) {
    Surface(
        modifier = if (isBoundedHeight) modifier.fillMaxSize() else modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = (if (isBoundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Viewport Top Control Bar: Mode Tabs + Optical Badges + Fullscreen Toggle
            if (!uiState.isViewerExpanded) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Viewport Mode Tabs
                    FlowRow(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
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

                    // Optical Status Badges: FFP / Zoom & Digital Cant Readout (non-interactive)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val mag = uiState.selectedReticle?.currentMagnification ?: uiState.scopeMagnification
                        val magLabel = if (uiState.selectedReticle?.isFirstFocalPlane == false) {
                            stringResource(R.string.sniper_scope_magnification_format, mag)
                        } else {
                            "FFP"
                        }
                        val cant = uiState.targetInput.cantAngleDegrees
                        val cantAbs = abs(cant)
                        val cantDotColor = when {
                            cantAbs < 1.0f -> MaterialTheme.colorScheme.primary
                            cantAbs < 3.0f -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.error
                        }
                        val badgeStyle = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp)

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = magLabel,
                                    style = badgeStyle,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(cantDotColor)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    // Reserve worst-case -180.0° width so live roll ticks never reflow the header row or resize the optic frame
                                    Box(contentAlignment = Alignment.CenterEnd) {
                                        Text(
                                            text = "-180.0°",
                                            style = badgeStyle,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier
                                                .alpha(0f)
                                                .clearAndSetSemantics {}
                                        )
                                        Text(
                                            text = "${"%.1f".format(Locale.US, cant)}°",
                                            style = badgeStyle,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        // Expand / Collapse Fullscreen Viewport Toggle
                        IconButton(
                            onClick = { onAction(SniperUiAction.ToggleViewerExpanded) },
                            modifier = Modifier.size(48.dp)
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
                        val reticleBoxModifier = if (isBoundedHeight) {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .heightIn(min = 120.dp)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 148.dp, max = if (uiState.isViewerExpanded) 216.dp else 188.dp)
                        }
                        Box(
                            modifier = reticleBoxModifier,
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
                                val corText = stringResource(R.string.sniper_coriolis_format, "%+.1f".format(Locale.US, coriolis))
                                val spinText = stringResource(R.string.sniper_spin_format, "%+.1f".format(Locale.US, spin))
                                val ajText = stringResource(R.string.sniper_aerodynamic_jump_format, "%+.1f".format(Locale.US, aj))
                                Text(
                                    text = "$corText • $spinText • $ajText",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        // Compact Reticle Micro-Controls Bar
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = uiState.showImpactMarker,
                                onClick = { onAction(SniperUiAction.ToggleImpactMarker) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(stringResource(R.string.sniper_reticle_impact), style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = uiState.showTargetSilhouette,
                                onClick = { onAction(SniperUiAction.ToggleTargetSilhouette) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = { Text(stringResource(R.string.sniper_reticle_silhouette), style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = onOpenReticlePicker,
                                modifier = Modifier.heightIn(min = 48.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = BallisticIcons.Target,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(uiState.selectedReticle.type.displayNameRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )

                            val illumLabel = when (uiState.reticleIlluminationMode) {
                                ReticleIlluminationMode.OFF -> stringResource(R.string.shot_timer_chip_off)
                                ReticleIlluminationMode.RED -> stringResource(R.string.tools_illumination_red)
                                ReticleIlluminationMode.GREEN -> stringResource(R.string.tools_illumination_green)
                            }
                            val nextIllumMode = when (uiState.reticleIlluminationMode) {
                                ReticleIlluminationMode.OFF -> ReticleIlluminationMode.RED
                                ReticleIlluminationMode.RED -> ReticleIlluminationMode.GREEN
                                ReticleIlluminationMode.GREEN -> ReticleIlluminationMode.OFF
                            }
                            val illumContainer = when (uiState.reticleIlluminationMode) {
                                ReticleIlluminationMode.RED -> MaterialTheme.colorScheme.errorContainer
                                ReticleIlluminationMode.GREEN -> MaterialTheme.colorScheme.primaryContainer
                                ReticleIlluminationMode.OFF -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val illumContent = when (uiState.reticleIlluminationMode) {
                                ReticleIlluminationMode.RED -> MaterialTheme.colorScheme.onErrorContainer
                                ReticleIlluminationMode.GREEN -> MaterialTheme.colorScheme.onPrimaryContainer
                                ReticleIlluminationMode.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            FilterChip(
                                selected = uiState.reticleIlluminationMode != ReticleIlluminationMode.OFF,
                                onClick = { onAction(SniperUiAction.CycleReticleIllumination(nextIllumMode)) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = illumContainer,
                                    selectedLabelColor = illumContent
                                ),
                                label = {
                                    Text(
                                        text = stringResource(R.string.sniper_reticle_illumination_format, illumLabel),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (uiState.reticleIlluminationMode != ReticleIlluminationMode.OFF) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            )
                        }
                    } else {
                        // Empty Reticle State
                        Box(
                            modifier = if (isBoundedHeight) {
                                Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 160.dp)
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = BallisticIcons.Target,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = stringResource(R.string.sniper_empty_solution_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Button(
                                    onClick = onOpenReticlePicker,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(stringResource(R.string.reticle_chooser_title))
                                }
                            }
                        }
                    }
                }
                ReticleDisplayMode.LARGE_DIAL_VIEW -> {
                    val dialBoxModifier = if (isBoundedHeight) {
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 4.dp)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                    }
                    Box(
                        modifier = dialBoxModifier,
                        contentAlignment = if (isBoundedHeight) Alignment.TopCenter else Alignment.Center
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
                        modifier = (if (isBoundedHeight) {
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        } else {
                            Modifier.fillMaxWidth()
                        }).padding(bottom = 4.dp)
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
                            modifier = if (isBoundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                            draft = rangeCardDraft,
                            isScrollable = isBoundedHeight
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
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(
                1.dp,
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                fontFamily = FontFamily.Monospace,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp)
            )
        }
    }
}
