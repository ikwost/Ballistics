package com.eli.testai.shottimer.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.model.DrillPreset
import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.StartDelayMode
import com.eli.testai.core.model.TimerOperatingMode
import java.util.Locale

@Composable
fun ShotTimerSetupBar(
    drillPreset: DrillPreset = DrillPreset.FREE_PRACTICE,
    operatingMode: TimerOperatingMode,
    delayMode: StartDelayMode,
    rangeEnvironment: RangeEnvironment,
    sensitivityThreshold: Float,
    echoLockoutMs: Int,
    parTimeMillis: Long?,
    onOpenDrillDialog: () -> Unit,
    onOpenModeDialog: () -> Unit,
    onOpenDelayDialog: () -> Unit,
    onOpenEnvDialog: () -> Unit,
    onOpenSensitivityDialog: () -> Unit,
    onOpenLockoutDialog: () -> Unit,
    onOpenParTimeDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drillLabel = "Drill: ${drillPreset.displayName}"
    val modeLabel = if (operatingMode == TimerOperatingMode.LIVE_FIRE) "Live Fire" else "Dry Fire"
    val delayLabel = when (delayMode) {
        StartDelayMode.RANDOM_1_3S -> "Delay: Rand 1-3s"
        StartDelayMode.FIXED_2S -> "Delay: 2.0s"
        StartDelayMode.FIXED_3S -> "Delay: 3.0s"
        StartDelayMode.INSTANT_0S -> "Delay: Instant"
    }
    val envLabel = when (rangeEnvironment) {
        RangeEnvironment.OUTDOOR_FAST -> "Env: Outdoor"
        RangeEnvironment.INDOOR_REVERB -> "Env: Indoor"
        RangeEnvironment.SUPPRESSED_22LR -> "Env: .22 LR / Supp"
    }
    val sensLabel = String.format(Locale.US, "Sens: %.2f", sensitivityThreshold)
    val lockoutLabel = "Lockout: ${echoLockoutMs}ms"
    val parLabel = if (parTimeMillis != null) {
        String.format(Locale.US, "Par: %.2fs", parTimeMillis / 1000.0)
    } else {
        "Par: Off"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Drill Preset Chip
        FilterChip(
            selected = drillPreset != DrillPreset.FREE_PRACTICE,
            onClick = onOpenDrillDialog,
            label = {
                Text(
                    text = drillLabel,
                    fontWeight = FontWeight.Bold
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            modifier = Modifier.semantics { contentDescription = drillLabel }
        )

        // Operating Mode Chip (Live Fire / Dry Fire)
        FilterChip(
            selected = operatingMode == TimerOperatingMode.DRY_FIRE,
            onClick = onOpenModeDialog,
            label = {
                Text(
                    text = modeLabel,
                    fontWeight = FontWeight.SemiBold
                )
            },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
            ),
            modifier = Modifier.semantics { contentDescription = modeLabel }
        )

        // Delay Mode Chip
        FilterChip(
            selected = false,
            onClick = onOpenDelayDialog,
            label = { Text(text = delayLabel, fontWeight = FontWeight.SemiBold) },
            modifier = Modifier.semantics { contentDescription = delayLabel }
        )

        // Range Environment Chip
        FilterChip(
            selected = false,
            onClick = onOpenEnvDialog,
            label = { Text(text = envLabel, fontWeight = FontWeight.SemiBold) },
            modifier = Modifier.semantics { contentDescription = envLabel }
        )

        // Sensitivity Chip
        FilterChip(
            selected = false,
            onClick = onOpenSensitivityDialog,
            label = { Text(text = sensLabel, fontWeight = FontWeight.SemiBold) },
            modifier = Modifier.semantics { contentDescription = sensLabel }
        )

        // Echo Lockout Chip
        FilterChip(
            selected = false,
            onClick = onOpenLockoutDialog,
            label = { Text(text = lockoutLabel, fontWeight = FontWeight.SemiBold) },
            modifier = Modifier.semantics { contentDescription = lockoutLabel }
        )

        // Par Time Chip
        FilterChip(
            selected = parTimeMillis != null,
            onClick = onOpenParTimeDialog,
            label = { Text(text = parLabel, fontWeight = FontWeight.SemiBold) },
            modifier = Modifier.semantics { contentDescription = parLabel }
        )
    }
}

