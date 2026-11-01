package com.eli.ballisticspec.shottimer.ui.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.shottimer.ui.ShotTimerPreviewFixtures
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiState

class ShotTimerUiStateProvider : PreviewParameterProvider<ShotTimerUiState.Ready> {
    override val values: Sequence<ShotTimerUiState.Ready> = sequenceOf(
        // S1: Ready / Standby (Idle)
        ShotTimerPreviewFixtures.ready(TimerState.Idle, withRifle = false),
        // S2: Active Countdown Delay (1200ms remaining)
        ShotTimerPreviewFixtures.ready(TimerState.Delay(remainingMs = 1200L, totalDelayMs = 2000L)),
        // S3: Live Firing Session (Shot 5, 04.82s elapsed)
        ShotTimerPreviewFixtures.ready(
            TimerState.Recording(elapsedMillis = 4820L, shotCount = 5, currentSplits = ShotTimerPreviewFixtures.shots.take(5)),
            records = ShotTimerPreviewFixtures.shots.take(5)
        ),
        // S4: Review Session with 6 Splits Table
        ShotTimerPreviewFixtures.ready(
            TimerState.Stopped(totalTimeMillis = 2320L, shotCount = 6, splits = ShotTimerPreviewFixtures.shots),
            records = ShotTimerPreviewFixtures.shots
        ),
        // S5: Par Time Exceeded Alert (Overtime Warning)
        ShotTimerPreviewFixtures.ready(
            TimerState.Recording(elapsedMillis = 5200L, shotCount = 6, currentSplits = ShotTimerPreviewFixtures.shots),
            records = ShotTimerPreviewFixtures.shots
        ).copy(parTimeMillis = 4000L)
    )
}
