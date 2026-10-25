package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.model.ReticleIlluminationMode

/**
 * Tactical Mission Tools ModalBottomSheet consolidating advanced calculators and utilities.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticalToolsBottomSheet(
    onDismiss: () -> Unit,
    onOpenWez: () -> Unit,
    onOpenMilling: () -> Unit,
    onOpenTruing: () -> Unit,
    onOpenMirage: () -> Unit,
    onOpenReticlePicker: () -> Unit,
    onSimulateShot: () -> Unit,
    isSimulatingShot: Boolean,
    reticleIlluminationMode: ReticleIlluminationMode,
    onCycleIllumination: () -> Unit,
    onOpenDaTool: () -> Unit = {},
    onOpenMovingTargetTool: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.tools_title),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ListItem(
                headlineContent = { Text(stringResource(R.string.tools_wez_title), fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(stringResource(R.string.tools_wez_description)) },
                leadingContent = { Icon(Icons.Default.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenWez() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text(stringResource(R.string.tools_milling_title), fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(stringResource(R.string.tools_milling_description)) },
                leadingContent = { Icon(Icons.Default.Straighten, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMilling() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text(stringResource(R.string.sniper_da_tool_title), fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(stringResource(R.string.tools_da_description)) },
                leadingContent = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenDaTool() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text(stringResource(R.string.tools_moving_title), fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(stringResource(R.string.tools_moving_description)) },
                leadingContent = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMovingTargetTool() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text(stringResource(R.string.tools_truing_title), fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(stringResource(R.string.tools_truing_description)) },
                leadingContent = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenTruing() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text(stringResource(R.string.tools_mirage_title), fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(stringResource(R.string.tools_mirage_description)) },
                leadingContent = { Icon(Icons.Default.Air, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMirage() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text(stringResource(R.string.tools_reticle_title), fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(stringResource(R.string.tools_reticle_description)) },
                leadingContent = { Icon(Icons.Default.Adjust, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenReticlePicker() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            val currentModeText = when (reticleIlluminationMode) {
                ReticleIlluminationMode.OFF -> stringResource(R.string.shot_timer_chip_off)
                ReticleIlluminationMode.RED -> stringResource(R.string.tools_illumination_red)
                ReticleIlluminationMode.GREEN -> stringResource(R.string.tools_illumination_green)
            }
            val offLabel = stringResource(R.string.shot_timer_chip_off)
            val redLabel = stringResource(R.string.tools_illumination_red)
            val greenLabel = stringResource(R.string.tools_illumination_green)

            ListItem(
                headlineContent = { Text(stringResource(R.string.tools_illumination_title), fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(stringResource(R.string.tools_illumination_format, currentModeText, offLabel, redLabel, greenLabel)) },
                leadingContent = { Icon(Icons.Default.Highlight, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onCycleIllumination() }
            )
        }
    }
}
