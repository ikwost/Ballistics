package com.eli.ballisticspec.shottimer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.shottimer.ui.history.ShotTimerHistoryScreen
import com.eli.ballisticspec.shottimer.ui.history.ShotTimerHistoryUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow

// Fixed monotonic milliseconds, not a recording/service fake. Metrics use the same shots.
internal object ShotTimerPreviewFixtures {
    val shots = listOf(1100L, 1350L, 1580L, 1820L, 2070L, 2320L).mapIndexed { i, time ->
        ShotRecord(id = "p1-shot-$i", sessionId = "p1-session", shotNumber = i + 1,
            splitTimeMillis = if (i == 0) time else time - listOf(1100L, 1350L, 1580L, 1820L, 2070L, 2320L)[i - 1],
            absoluteTimeMillis = time, peakRms = 0.85f)
    }

    fun ready(timerState: TimerState, records: List<ShotRecord> = emptyList(), withRifle: Boolean = true) = ShotTimerUiState.Ready(
        timerState = timerState, activeProfile = null,
        displayRifleName = if (withRifle) "Preview carbine" else null,
        displayCaliberName = if (withRifle) "5.56 NATO" else null, isCustomRifle = withRifle,
        sensitivityThreshold = 0.8f, echoLockoutMs = 100, delayMode = StartDelayMode.RANDOM_1_3S,
        parTimeMillis = 3000L, rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
        operatingMode = TimerOperatingMode.LIVE_FIRE, drillPreset = DrillPreset.BILL_DRILL,
        highVisHud = false, splits = records.toImmutableList(),
        metrics = CalculateShotSplitsUseCase().calculate(records)
    )

    // Renderer environment MUST be pinned to en_US/UTC; the production card formats JVM defaults.
    // 2024-01-01T00:00:00Z. Six shots, 2.320s total, .244s mean split, .230/.250 best/worst.
    val history = ShotTimerHistoryUiState.Success(sessions = persistentListOf(ShotTimerSession(
        id = "p1-session", title = "Bill Drill – six shots", timestampEpochMillis = 1704067200000L,
        totalTimeMillis = 2320L, shotCount = 6, firstShotMillis = 1100L,
        averageSplitMillis = 244L, bestSplitMillis = 230L, worstSplitMillis = 250L,
        parTimeMillis = 3000L, drillPreset = DrillPreset.BILL_DRILL,
        profileName = "Preview carbine", shots = shots
    )))
}

@Composable
private fun TimerStatePreview(state: ShotTimerUiState.Ready) {
    BallisticPreviewEnvironment(darkTheme = false) {
        ShotTimerScreen(state = state, liveRmsFlow = remember { MutableStateFlow(0.55f) },
            onAction = {}, onStartClick = {}, onOpenSensClick = {}, showSensDialog = false,
            onDismissSensDialog = {}, onShareClick = {}, onNavigateBack = {},
            onNavigateToHistory = {}, onNavigateToHitFactor = { _, _, _ -> })
    }
}

@Preview(name = "Timer - idle without rifle", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TimerIdleNoRiflePreview() = TimerStatePreview(ShotTimerPreviewFixtures.ready(TimerState.Idle, withRifle = false))

@Preview(name = "Timer - stopped one shot", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TimerStoppedOneShotPreview() {
    val shots = ShotTimerPreviewFixtures.shots.take(1)
    TimerStatePreview(ShotTimerPreviewFixtures.ready(TimerState.Stopped(1100L, 1, shots), shots))
}

@Preview(name = "Timer - stopped exceeded par", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TimerStoppedExceededParPreview() {
    val shots = ShotTimerPreviewFixtures.shots
    TimerStatePreview(
        ShotTimerPreviewFixtures.ready(
            TimerState.Stopped(2320L, shots.size, shots),
            shots
        ).copy(parTimeMillis = 2000L)
    )
}

@Preview(name = "Timer - interrupted", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TimerInterruptedPreview() = TimerStatePreview(ShotTimerPreviewFixtures.ready(TimerState.Interrupted("Audio capture interrupted")))

@Composable
private fun TimerHistoryPreview(state: ShotTimerHistoryUiState) {
    BallisticPreviewEnvironment(darkTheme = false) {
        ShotTimerHistoryScreen(state, {}, {}, onNavigateToHitFactor = { _, _, _ -> })
    }
}

@Preview(name = "Timer history - loading", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TimerHistoryLoadingPreview() = TimerHistoryPreview(ShotTimerHistoryUiState.Loading)

@Preview(name = "Timer history - empty", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TimerHistoryEmptyPreview() = TimerHistoryPreview(ShotTimerHistoryUiState.Success(persistentListOf()))

@Preview(name = "Timer history - populated UTC", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TimerHistoryPopulatedPreview() = TimerHistoryPreview(ShotTimerPreviewFixtures.history)

@BallisticThemePreviews
@Composable
private fun ShotTimerScreen_StateMatrix_Preview(
    @PreviewParameter(com.eli.ballisticspec.shottimer.ui.preview.ShotTimerUiStateProvider::class) state: ShotTimerUiState.Ready
) {
    BallisticPreviewEnvironment {
        ShotTimerScreen(
            state = state,
            liveRmsFlow = remember { MutableStateFlow(0.55f) },
            onAction = {},
            onStartClick = {},
            onOpenSensClick = {},
            showSensDialog = false,
            onDismissSensDialog = {},
            onShareClick = {},
            onNavigateBack = {},
            onNavigateToHistory = {},
            onNavigateToHitFactor = { _, _, _ -> }
        )
    }
}
