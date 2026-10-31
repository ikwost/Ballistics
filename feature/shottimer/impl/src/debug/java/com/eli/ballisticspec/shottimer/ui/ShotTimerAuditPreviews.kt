package com.eli.ballisticspec.shottimer.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow

// Stable, internally consistent samples; no service, microphone or persistence is involved.
private fun auditShots(count: Int, parMillis: Long = 3000L): List<ShotRecord> {
    val times = listOf(1100L, 1350L, 1580L, 1820L, 2070L, 2320L)
    return times.take(count).mapIndexed { index, time ->
        ShotRecord(
            id = "preview-$index",
            sessionId = "preview-session",
            shotNumber = index + 1,
            splitTimeMillis = if (index == 0) time else time - times[index - 1],
            absoluteTimeMillis = time,
            isLate = time > parMillis,
            deltaToParMillis = if (time > parMillis) time - parMillis else null
        )
    }
}

private fun auditState(timerState: TimerState, shots: List<ShotRecord>, parMillis: Long) =
    ShotTimerUiState.Ready(
        timerState = timerState,
        activeProfile = null,
        displayRifleName = "AR-15 / M4",
        displayCaliberName = "5.56 NATO",
        isCustomRifle = false,
        sensitivityThreshold = 0.8f,
        echoLockoutMs = 100,
        delayMode = StartDelayMode.RANDOM_1_3S,
        parTimeMillis = parMillis,
        rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
        operatingMode = TimerOperatingMode.LIVE_FIRE,
        drillPreset = DrillPreset.BILL_DRILL,
        highVisHud = false,
        splits = shots.toImmutableList(),
        metrics = CalculateShotSplitsUseCase().calculate(shots)
    )

@Composable
private fun AuditTimerScreen(state: ShotTimerUiState.Ready, dark: Boolean = false, sensitivity: Boolean = false) {
    BallisticPreviewEnvironment(darkTheme = dark) {
        ShotTimerScreen(
            state = state,
            liveRmsFlow = androidx.compose.runtime.remember { MutableStateFlow(0.55f) },
            onAction = {},
            onStartClick = {},
            onOpenSensClick = {},
            showSensDialog = sensitivity,
            onDismissSensDialog = {},
            onShareClick = {},
            onNavigateBack = {},
            onNavigateToHistory = {},
            onNavigateToHitFactor = { _, _, _ -> }
        )
    }
}

@Preview(name = "Audit - Stopped - six shots", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun AuditStoppedSixShots() {
    val shots = auditShots(6)
    AuditTimerScreen(auditState(TimerState.Stopped(2320L, shots.size, shots), shots, 3000L))
}

@Preview(name = "P0 - Stopped six shots - light", widthDp = 360, heightDp = 800, locale = "en", fontScale = 1f)
@Composable
private fun PreviewStoppedSixShotsLight() {
    val shots = auditShots(6)
    AuditTimerScreen(auditState(TimerState.Stopped(2320L, shots.size, shots), shots, 3000L))
}

@Preview(name = "P0 - Stopped six shots - dark", widthDp = 360, heightDp = 800, locale = "en", fontScale = 1f)
@Composable
private fun PreviewStoppedSixShotsDark() {
    val shots = auditShots(6)
    AuditTimerScreen(auditState(TimerState.Stopped(2320L, shots.size, shots), shots, 3000L), dark = true)
}

@Preview(name = "Audit - Stopped - over par dark", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun AuditStoppedOverParDark() {
    val shots = auditShots(6, parMillis = 2000L)
    AuditTimerScreen(auditState(TimerState.Stopped(2320L, shots.size, shots, true), shots, 2000L), dark = true)
}

@Preview(name = "Audit - Stopped - empty large text", widthDp = 320, heightDp = 640, fontScale = 1.5f, showBackground = true)
@Composable
private fun AuditStoppedEmptyLargeText() {
    val shots = emptyList<ShotRecord>()
    AuditTimerScreen(auditState(TimerState.Stopped(2800L, 0, shots), shots, 3000L))
}

@Composable
private fun AuditLandscapeScreen() {
    val shots = auditShots(6)
    val landscape = Configuration(LocalConfiguration.current).apply {
        orientation = Configuration.ORIENTATION_LANDSCAPE
    }
    CompositionLocalProvider(LocalConfiguration provides landscape) {
        AuditTimerScreen(auditState(TimerState.Stopped(2320L, shots.size, shots), shots, 3000L))
    }
}

@Preview(name = "Audit - Stopped - landscape compact", widthDp = 800, heightDp = 360, showBackground = true)
@Composable
private fun AuditStoppedLandscape() {
    AuditLandscapeScreen()
}

@Preview(name = "Audit - Stopped - landscape wide", widthDp = 960, heightDp = 480, showBackground = true)
@Composable
private fun AuditStoppedLandscapeWide() {
    AuditLandscapeScreen()
}

@Preview(name = "Audit - Recording - three shots", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun AuditRecordingThreeShots() {
    val shots = auditShots(3)
    AuditTimerScreen(auditState(TimerState.Recording(2500L, shots.size, shots), shots, 3000L), dark = true)
}

@Preview(name = "Audit - Countdown", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun AuditCountdown() {
    AuditTimerScreen(auditState(TimerState.Delay(1200L, 3000L), emptyList(), 3000L))
}

@Preview(name = "Audit - Sensitivity", widthDp = 390, heightDp = 844, showBackground = true)
@Composable
private fun AuditSensitivity() {
    AuditTimerScreen(auditState(TimerState.Idle, emptyList(), 3000L), sensitivity = true)
}
