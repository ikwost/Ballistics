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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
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
    val drillLabel = stringResource(R.string.shot_timer_drill_prefix, drillPreset.displayName)
    val modeLabel = if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
        stringResource(R.string.shot_timer_mode_live_chip)
    } else {
        stringResource(R.string.shot_timer_mode_dry_chip)
    }
    val delayLabel = when (delayMode) {
        StartDelayMode.RANDOM_1_3S -> stringResource(R.string.shot_timer_delay_random_chip)
        StartDelayMode.FIXED_2S -> stringResource(R.string.shot_timer_delay_2s_chip)
        StartDelayMode.FIXED_3S -> stringResource(R.string.shot_timer_delay_3s_chip)
        StartDelayMode.INSTANT_0S -> stringResource(R.string.shot_timer_delay_instant_chip)
    }
    val envLabel = when (rangeEnvironment) {
        RangeEnvironment.OUTDOOR_FAST -> stringResource(R.string.shot_timer_env_outdoor_chip)
        RangeEnvironment.INDOOR_REVERB -> stringResource(R.string.shot_timer_env_indoor_chip)
        RangeEnvironment.SUPPRESSED_22LR -> stringResource(R.string.shot_timer_env_suppressed_chip)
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

