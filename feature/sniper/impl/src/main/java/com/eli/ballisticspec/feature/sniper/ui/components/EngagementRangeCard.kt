package com.eli.ballisticspec.feature.sniper.ui.components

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.domain.util.UnitConverterUtil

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
    BallisticSpecCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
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
                val primaryLabel = if (isMetric) "${targetDistM.toInt()} m (${targetDistYards} yd)" else "${targetDistYards} yd (${targetDistM.toInt()} m)"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "RANGE: ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ) {
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.titleMedium.withTabularDigits(),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onOpenDirectInput,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Direct Keypad Input",
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Continuous Distance Slider
            Slider(
                value = targetDistM,
                onValueChange = onUpdateDistance,
                valueRange = 25f..2000f,
                modifier = Modifier.fillMaxWidth()
            )

            // Micro Steppers Row (-10, -1, +1, +10)
            DistanceMicroSteppers(
                isMetric = isMetric,
                unitSymbol = unitSymbol,
                onAdjustDistance = onAdjustDistanceStep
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
            Text("-10$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(-step1) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text("-1$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(step1) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text("+1$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(step10) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text("+10$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
    }
}
