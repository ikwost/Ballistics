package com.eli.ballisticspec.feature.hitfactor.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import kotlin.math.roundToLong

private fun roundToTwoDecimals(value: Double): Double {
    return (value * 100.0).roundToLong() / 100.0
}

@Composable
fun HitFactorStageTimeCard(
    timeSeconds: Double,
    rawTimeString: String,
    initialTimerSeconds: Double?,
    onTimeChange: (Double) -> Unit,
    onRawTimeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    BallisticSpecCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.shot_timer_hf_stage_time_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )

            // Primary Stepper & Direct Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Large 48dp Minus Button
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val updated = maxOf(0.01, roundToTwoDecimals(timeSeconds - 0.10))
                        onTimeChange(updated)
                    },
                    enabled = timeSeconds > 0.01,
                    modifier = Modifier
                        .size(48.dp)
                        .minimumInteractiveComponentSize(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Icon(
                        imageVector = BallisticIcons.Remove,
                        contentDescription = stringResource(R.string.shot_timer_hf_sub_time_cd, "0.1"),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Center Direct Numeric Text Field
                Box(modifier = Modifier.weight(1f)) {
                    BallisticSpecTextField(
                        value = rawTimeString,
                        onValueChange = onRawTimeChange,
                        label = null,
                        placeholder = "0.00",
                        suffix = "s",
                        isNumericOnly = true,
                        allowDecimals = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Large 48dp Plus Button
                FilledTonalIconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val updated = minOf(999.99, roundToTwoDecimals(timeSeconds + 0.10))
                        onTimeChange(updated)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .minimumInteractiveComponentSize(),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                ) {
                    Icon(
                        imageVector = BallisticIcons.Add,
                        contentDescription = stringResource(R.string.shot_timer_hf_add_time_cd, "0.1"),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Secondary Quick Adjustment Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickTimeChip(
                    label = "-1.0s",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTimeChange(maxOf(0.01, roundToTwoDecimals(timeSeconds - 1.0)))
                    }
                )
                QuickTimeChip(
                    label = "-0.5s",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTimeChange(maxOf(0.01, roundToTwoDecimals(timeSeconds - 0.5)))
                    }
                )
                QuickTimeChip(
                    label = "+0.5s",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTimeChange(minOf(999.99, roundToTwoDecimals(timeSeconds + 0.5)))
                    }
                )
                QuickTimeChip(
                    label = "+1.0s",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTimeChange(minOf(999.99, roundToTwoDecimals(timeSeconds + 1.0)))
                    }
                )

                if (initialTimerSeconds != null && initialTimerSeconds > 0.0 && timeSeconds != roundToTwoDecimals(initialTimerSeconds)) {
                    QuickTimeChip(
                        label = stringResource(R.string.shot_timer_hf_reset_to_timer, initialTimerSeconds),
                        isAccent = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTimeChange(roundToTwoDecimals(initialTimerSeconds))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTimeChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = MaterialTheme.shapes.small,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
            containerColor = if (isAccent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (isAccent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}
