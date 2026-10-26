package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import java.util.Locale

/**
 * Unified Engagement Range Card consolidating quick chips, continuous slider, and micro-steppers.
 */
@Composable
fun EngagementRangeCard(
    targetDistM: Float,
    targetDistDisplay: Int,
    targetDistYards: Int,
    unitSymbol: String,
    isMetric: Boolean,
    onUpdateDistance: (Float) -> Unit,
    onAdjustDistanceStep: (Float) -> Unit,
    onOpenDirectInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            // Distance Header + Direct Input Icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDirectInput() }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val metersLabel = when {
                    !targetDistM.isFinite() -> "—"
                    targetDistM.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble() -> targetDistM.toInt().toString()
                    else -> String.format(Locale.US, "%.3e", targetDistM.toDouble())
                }
                val ordinaryYards = UnitConverterUtil.convertMetersToYards(targetDistM)
                val yardsLabel = when {
                    !targetDistM.isFinite() -> "—"
                    ordinaryYards.isFinite() && ordinaryYards.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble() -> targetDistYards.toString()
                    else -> String.format(Locale.US, "%.3e", targetDistM.toDouble() / 0.9144)
                }
                val primaryLabel = if (isMetric) "$metersLabel m ($yardsLabel yd)" else "$yardsLabel yd ($metersLabel m)"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.sniper_range_prefix),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = onOpenDirectInput
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.sniper_direct_keypad_input_cd)
                    )
                }
            }

            // Continuous Distance Slider
            Slider(
                value = if (targetDistM.isFinite()) targetDistM else 25f,
                onValueChange = onUpdateDistance,
                valueRange = 25f..2000f,
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Micro-Steppers (-10, -1, +1, +10)
            DistanceMicroSteppers(
                isMetric = isMetric,
                unitSymbol = unitSymbol,
                onAdjustDistance = onAdjustDistanceStep,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

@Composable
fun DistanceMicroSteppers(
    isMetric: Boolean,
    unitSymbol: String,
    onAdjustDistance: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val step10 = if (isMetric) 10.0f else UnitConverterUtil.convertYardsToMeters(10f)
    val step1 = if (isMetric) 1.0f else UnitConverterUtil.convertYardsToMeters(1f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        OutlinedButton(
            onClick = { onAdjustDistance(-step10) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text("-10$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(-step1) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text("-1$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(step1) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text("+1$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(step10) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text("+10$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
        }
    }
}
