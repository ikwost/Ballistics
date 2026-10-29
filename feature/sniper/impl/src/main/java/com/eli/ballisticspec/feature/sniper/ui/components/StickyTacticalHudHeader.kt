package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.StageTarget

/**
 * Sticky Tactical HUD Header pinned right below TopAppBar.
 * Holds PRS match countdown timer and rapid stage target selector chips.
 */
@Composable
fun StickyTacticalHudHeader(
    stageTargets: List<StageTarget>,
    activeStageTargetId: String?,
    stageTimerSecondsRemaining: Int?,
    isStageTimerRunning: Boolean,
    onSelectStageTarget: (String) -> Unit,
    onToggleStageTimer: () -> Unit,
    onResetStageTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Stage Timer Strip
            val remainingSec = stageTimerSecondsRemaining ?: 90
            val isUrgent = remainingSec <= 15 && isStageTimerRunning
            val timerColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                    onClick = onToggleStageTimer
                ) {
                    Icon(
                        imageVector = if (isStageTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isStageTimerRunning) stringResource(R.string.sniper_pause_stage_timer_cd) else stringResource(R.string.sniper_start_stage_timer_cd),
                        tint = timerColor
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                val mins = remainingSec / 60
                val secs = remainingSec % 60
                Text(
                    text = "%02d:%02d".format(mins, secs),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Black,
                        color = timerColor
                    ).withTabularDigits()
                )

                IconButton(
                    onClick = onResetStageTimer
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.sniper_reset_stage_timer_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // PRS Stage Targets Chips
            if (stageTargets.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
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
                            label = {
                                Text(
                                    text = stageTarget.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
