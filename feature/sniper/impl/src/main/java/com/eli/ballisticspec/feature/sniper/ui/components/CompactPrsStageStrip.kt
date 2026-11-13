package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.StageTarget
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

/**
 * Shared stage strip resolver uniting range-card targets and PRS stage targets.
 * Preserves distance suffix so exact target-card name assertions remain unambiguous.
 */
@Composable
internal fun UnifiedPrsStageStrip(
    uiState: SniperUiState,
    isMetric: Boolean,
    onAction: (SniperUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasRangeTargets = uiState.rangeCardTargets.isNotEmpty()
    val stripTargets = if (hasRangeTargets) {
        uiState.rangeCardTargets.map { target ->
            StageTarget(
                id = target.id,
                name = "${target.name} · ${formatRangeLabel(target.distanceMeters, isMetric)}",
                distanceMeters = target.distanceMeters,
                azimuthHeadingDegrees = target.azimuthDegrees,
                lookAngleDegrees = target.lookAngleDegrees
            )
        }
    } else {
        uiState.stageTargets
    }
    val activeId = if (hasRangeTargets) uiState.activeTargetId else uiState.activeStageTargetId
    val onSelect: (String) -> Unit = if (hasRangeTargets) {
        { onAction(SniperUiAction.SelectRangeCardTarget(it)) }
    } else {
        { onAction(SniperUiAction.SelectStageTarget(it)) }
    }
    CompactPrsStageStrip(
        stageTargets = stripTargets,
        activeStageTargetId = activeId,
        stageTimerSecondsRemaining = uiState.stageTimerSecondsRemaining,
        isStageTimerRunning = uiState.isStageTimerRunning,
        onSelectStageTarget = onSelect,
        onToggleStageTimer = { onAction(SniperUiAction.ToggleStageTimer) },
        onResetStageTimer = { onAction(SniperUiAction.ResetStageTimer) },
        modifier = modifier
    )
}

/**
 * Ultra-Compact 32dp PRS Stage Strip.
 * Conditionally rendered only when stage targets are loaded, freeing 40dp of vertical
 * space during casual bench zeroing or hunting sessions.
 */
@Composable
fun CompactPrsStageStrip(
    stageTargets: List<StageTarget>,
    activeStageTargetId: String?,
    stageTimerSecondsRemaining: Int?,
    isStageTimerRunning: Boolean,
    onSelectStageTarget: (String) -> Unit,
    onToggleStageTimer: () -> Unit,
    onResetStageTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = stageTargets.isNotEmpty(),
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: PRS Stage Target Selector Chips with scroll overflow cue
                val listState = rememberLazyListState()
                val canScrollForward by remember { derivedStateOf { listState.canScrollForward } }
                Box(modifier = Modifier.weight(1f)) {
                    LazyRow(
                        state = listState,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(
                            items = stageTargets,
                            key = { it.id },
                            contentType = { "stage_target" }
                        ) { stageTarget ->
                            val isSelected = activeStageTargetId == stageTarget.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectStageTarget(stageTarget.id) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                label = {
                                    Text(
                                        text = stageTarget.name,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    if (canScrollForward) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 2.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .padding(2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right: Compact Integrated 90s PRS Stopwatch Badge
                val remainingSec = stageTimerSecondsRemaining ?: 90
                val isUrgent = remainingSec <= 15 && isStageTimerRunning
                val timerColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                    ) {
                        IconButton(
                            onClick = onToggleStageTimer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isStageTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isStageTimerRunning) {
                                    stringResource(R.string.sniper_pause_stage_timer_cd)
                                } else {
                                    stringResource(R.string.sniper_start_stage_timer_cd)
                                },
                                tint = timerColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        val mins = remainingSec / 60
                        val secs = remainingSec % 60
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = timerColor
                            ).withTabularDigits(),
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )

                        IconButton(
                            onClick = onResetStageTimer,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.sniper_reset_stage_timer_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
