package com.eli.ballisticspec.feature.hitfactor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.ScoringPowerFactor

@Composable
fun HitFactorScoringCard(
    aHits: Int,
    cHits: Int,
    dHits: Int,
    powerFactor: ScoringPowerFactor,
    totalShots: Int,
    totalHits: Int,
    initialShotsCount: Int,
    onIncrementA: () -> Unit,
    onDecrementA: () -> Unit,
    onIncrementC: () -> Unit,
    onDecrementC: () -> Unit,
    onIncrementD: () -> Unit,
    onDecrementD: () -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticSpecCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.shot_timer_hf_scoring_section),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )

                val (statusText, statusColor) = when {
                    initialShotsCount <= 0 -> {
                        stringResource(R.string.shot_timer_hf_shots_total_format, totalHits) to MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    totalShots == initialShotsCount -> {
                        stringResource(R.string.shot_timer_hf_shots_accounted_format, totalShots, initialShotsCount) to MaterialTheme.colorScheme.primary
                    }
                    totalShots < initialShotsCount -> {
                        stringResource(R.string.shot_timer_hf_shots_uncounted, totalShots, initialShotsCount, initialShotsCount - totalShots) to MaterialTheme.colorScheme.tertiary
                    }
                    else -> {
                        stringResource(R.string.shot_timer_hf_shots_extra, totalShots, initialShotsCount, totalShots - initialShotsCount) to MaterialTheme.colorScheme.secondary
                    }
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor
                )
            }

            HitCounterRow(
                label = stringResource(R.string.shot_timer_hf_a_hits, 5),
                count = aHits,
                onIncrement = onIncrementA,
                onDecrement = onDecrementA,
                badgeColor = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            HitCounterRow(
                label = stringResource(R.string.shot_timer_hf_c_hits, if (powerFactor == ScoringPowerFactor.MAJOR) 4 else 3),
                count = cHits,
                onIncrement = onIncrementC,
                onDecrement = onDecrementC,
                badgeColor = MaterialTheme.colorScheme.tertiary
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            HitCounterRow(
                label = stringResource(R.string.shot_timer_hf_d_hits, if (powerFactor == ScoringPowerFactor.MAJOR) 2 else 1),
                count = dHits,
                onIncrement = onIncrementD,
                onDecrement = onDecrementD,
                badgeColor = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
fun HitCounterRow(
    label: String,
    count: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    badgeColor: Color,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val incCd = stringResource(R.string.shot_timer_hf_inc_cd, label)
    val decCd = stringResource(R.string.shot_timer_hf_dec_cd, label)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDecrement()
                },
                enabled = count > 0,
                modifier = Modifier
                    .size(44.dp)
                    .minimumInteractiveComponentSize(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Icon(
                    imageVector = BallisticIcons.Remove,
                    contentDescription = decCd,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(36.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            FilledTonalIconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onIncrement()
                },
                modifier = Modifier
                    .size(44.dp)
                    .minimumInteractiveComponentSize(),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Icon(
                    imageVector = BallisticIcons.Add,
                    contentDescription = incCd,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
