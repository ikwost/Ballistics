package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDropdownChip
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.ui.mapper.displayNameRes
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
    val drillValue = stringResource(drillPreset.displayNameRes)
    val modeValue = if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
        stringResource(R.string.shot_timer_mode_live_chip)
    } else {
        stringResource(R.string.shot_timer_mode_dry_chip)
    }
    val delayValue = when (delayMode) {
        StartDelayMode.RANDOM_1_3S -> stringResource(R.string.shot_timer_delay_random_chip).removePrefix("Delay: ").removePrefix("Ret: ")
        StartDelayMode.RANDOM_1_4S -> stringResource(R.string.shot_timer_delay_random_1_4s_chip).removePrefix("Delay: ").removePrefix("Ret: ")
        StartDelayMode.FIXED_2S -> stringResource(R.string.shot_timer_delay_2s_chip).removePrefix("Delay: ").removePrefix("Ret: ")
        StartDelayMode.FIXED_3S -> stringResource(R.string.shot_timer_delay_3s_chip).removePrefix("Delay: ").removePrefix("Ret: ")
        StartDelayMode.INSTANT_0S -> stringResource(R.string.shot_timer_delay_instant_chip).removePrefix("Delay: ").removePrefix("Ret: ")
    }
    val envValue = when (rangeEnvironment) {
        RangeEnvironment.OUTDOOR_FAST -> stringResource(R.string.shot_timer_chip_outdoor)
        RangeEnvironment.INDOOR_REVERB -> stringResource(R.string.shot_timer_chip_indoor)
        RangeEnvironment.SUPPRESSED_22LR -> stringResource(R.string.shot_timer_chip_suppressed)
    }
    val sensValue = String.format(Locale.US, "%.2f", sensitivityThreshold)
    val lockoutValue = stringResource(R.string.unit_time_ms_format, echoLockoutMs)
    val parValue = if (parTimeMillis != null) {
        String.format(Locale.US, "%.2fs", parTimeMillis / 1000.0)
    } else {
        stringResource(R.string.shot_timer_chip_off)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BallisticSpecDropdownChip(label = stringResource(R.string.shot_timer_chip_drill), value = drillValue, onClick = onOpenDrillDialog)
        BallisticSpecDropdownChip(label = stringResource(R.string.shot_timer_chip_mode), value = modeValue, onClick = onOpenModeDialog)
        BallisticSpecDropdownChip(label = stringResource(R.string.shot_timer_chip_delay), value = delayValue, onClick = onOpenDelayDialog)
        BallisticSpecDropdownChip(label = stringResource(R.string.shot_timer_chip_env), value = envValue, onClick = onOpenEnvDialog)
        BallisticSpecDropdownChip(label = stringResource(R.string.shot_timer_chip_sens), value = sensValue, onClick = onOpenSensitivityDialog)
        BallisticSpecDropdownChip(label = stringResource(R.string.shot_timer_chip_lockout), value = lockoutValue, onClick = onOpenLockoutDialog)
        BallisticSpecDropdownChip(label = stringResource(R.string.shot_timer_chip_par), value = parValue, onClick = onOpenParTimeDialog)
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun ShotTimerSetupBarLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        ShotTimerSetupBar(
            operatingMode = TimerOperatingMode.LIVE_FIRE,
            delayMode = StartDelayMode.RANDOM_1_3S,
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
            sensitivityThreshold = 0.80f,
            echoLockoutMs = 100,
            parTimeMillis = null,
            onOpenDrillDialog = {},
            onOpenModeDialog = {},
            onOpenDelayDialog = {},
            onOpenEnvDialog = {},
            onOpenSensitivityDialog = {},
            onOpenLockoutDialog = {},
            onOpenParTimeDialog = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun ShotTimerSetupBarDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotTimerSetupBar(
            operatingMode = TimerOperatingMode.DRY_FIRE,
            delayMode = StartDelayMode.FIXED_2S,
            rangeEnvironment = RangeEnvironment.INDOOR_REVERB,
            sensitivityThreshold = 0.65f,
            echoLockoutMs = 120,
            parTimeMillis = 3000L,
            onOpenDrillDialog = {},
            onOpenModeDialog = {},
            onOpenDelayDialog = {},
            onOpenEnvDialog = {},
            onOpenSensitivityDialog = {},
            onOpenLockoutDialog = {},
            onOpenParTimeDialog = {}
        )
    }
}

