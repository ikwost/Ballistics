package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode

/**
 * Material 3 SingleChoiceSegmentedButtonRow for Mode Selection.
 * Dedicated icons with zero redundant checkmark clutter.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeSegmentedSelector(
    currentMode: ReticleDisplayMode,
    onSelectMode: (ReticleDisplayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        SegmentedButton(
            selected = currentMode == ReticleDisplayMode.RETICLE_VIEW,
            onClick = { onSelectMode(ReticleDisplayMode.RETICLE_VIEW) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
            icon = {}
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Adjust,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(stringResource(R.string.sniper_mode_reticle), style = MaterialTheme.typography.labelSmall)
            }
        }
        SegmentedButton(
            selected = currentMode == ReticleDisplayMode.LARGE_DIAL_VIEW,
            onClick = { onSelectMode(ReticleDisplayMode.LARGE_DIAL_VIEW) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
            icon = {}
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(stringResource(R.string.sniper_mode_turrets), style = MaterialTheme.typography.labelSmall)
            }
        }
        SegmentedButton(
            selected = currentMode == ReticleDisplayMode.RANGE_CARD_VIEW,
            onClick = { onSelectMode(ReticleDisplayMode.RANGE_CARD_VIEW) },
            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
            icon = {}
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.TableChart,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Text(stringResource(R.string.sniper_mode_table), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
