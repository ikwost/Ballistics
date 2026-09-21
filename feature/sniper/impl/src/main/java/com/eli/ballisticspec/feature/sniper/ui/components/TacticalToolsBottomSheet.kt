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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        title = "Tactical Mission Tools",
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
                headlineContent = { Text("Monte Carlo WEZ Simulation", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("1,000-pass Weapon Employment Zone statistical hit probability") },
                leadingContent = { Icon(Icons.Default.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenWez() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text("Optical Reticle Milling Ranging", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Stadia mil-relation range estimation for known targets") },
                leadingContent = { Icon(Icons.Default.Straighten, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMilling() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text("Density Altitude (DA) Inversion Tool", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Compute true station pressure from DA and ambient temperature") },
                leadingContent = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenDaTool() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text("Moving Target Speed Estimator", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Reticle subtension stopwatch crossing speed calculator") },
                leadingContent = { Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMovingTargetTool() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text("Trajectory Validation (Truing)", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Calibrate actual velocity or BC against observed drops") },
                leadingContent = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenTruing() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text("Mirage & Foliage Wind Guide", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Estimate crosswind speed from heat waves and vegetation") },
                leadingContent = { Icon(Icons.Default.Air, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMirage() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text("Select Scope Reticle Pattern", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Switch between Mil-Dot, Christmas Tree, MOA Hash, BDC") },
                leadingContent = { Icon(Icons.Default.Adjust, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenReticlePicker() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

            ListItem(
                headlineContent = { Text("Cycle Reticle Illumination", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Mode: ${reticleIlluminationMode.name} (Off / Red / Green)") },
                leadingContent = { Icon(Icons.Default.Highlight, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onCycleIllumination() }
            )
        }
    }
}
