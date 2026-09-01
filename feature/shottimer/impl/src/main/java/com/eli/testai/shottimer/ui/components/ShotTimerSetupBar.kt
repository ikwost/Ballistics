package com.eli.testai.shottimer.ui.components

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
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecDropdownChip
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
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
    val drillValue = drillPreset.displayName
    val modeValue = if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
        stringResource(R.string.shot_timer_mode_live_chip)
    } else {
        stringResource(R.string.shot_timer_mode_dry_chip)
    }
    val delayValue = when (delayMode) {
        StartDelayMode.RANDOM_1_3S -> "Rand 1-3s"
        StartDelayMode.RANDOM_1_4S -> "IPSC 1-4s"
        StartDelayMode.FIXED_2S -> "2.0s"
        StartDelayMode.FIXED_3S -> "3.0s"
        StartDelayMode.INSTANT_0S -> "Instant"
    }
    val envValue = when (rangeEnvironment) {
        RangeEnvironment.OUTDOOR_FAST -> "Outdoor"
        RangeEnvironment.INDOOR_REVERB -> "Indoor"
        RangeEnvironment.SUPPRESSED_22LR -> ".22LR/Supp"
    }
    val sensValue = String.format(Locale.US, "%.2f", sensitivityThreshold)
    val lockoutValue = "${echoLockoutMs}ms"
    val parValue = if (parTimeMillis != null) {
        String.format(Locale.US, "%.2fs", parTimeMillis / 1000.0)
    } else {
        "Off"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BallisticSpecDropdownChip(label = "Drill", value = drillValue, onClick = onOpenDrillDialog)
        BallisticSpecDropdownChip(label = "Mode", value = modeValue, onClick = onOpenModeDialog)
        BallisticSpecDropdownChip(label = "Delay", value = delayValue, onClick = onOpenDelayDialog)
        BallisticSpecDropdownChip(label = "Env", value = envValue, onClick = onOpenEnvDialog)
        BallisticSpecDropdownChip(label = "Sens", value = sensValue, onClick = onOpenSensitivityDialog)
        BallisticSpecDropdownChip(label = "Lockout", value = lockoutValue, onClick = onOpenLockoutDialog)
        BallisticSpecDropdownChip(label = "Par", value = parValue, onClick = onOpenParTimeDialog)
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun ShotTimerSetupBarLightPreview() {
    TestAiTheme(darkTheme = false) {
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
    TestAiTheme(darkTheme = true) {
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

