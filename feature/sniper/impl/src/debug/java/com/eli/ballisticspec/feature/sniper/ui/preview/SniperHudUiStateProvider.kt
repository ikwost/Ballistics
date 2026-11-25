package com.eli.ballisticspec.feature.sniper.ui.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TransonicState
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

class SniperHudUiStateProvider : PreviewParameterProvider<SniperUiState> {
    override val values: Sequence<SniperUiState> = sequenceOf(
        // S1: Solved Nominal (Mil-Dot Reticle)
        SniperVisualFixtures.solved,
        // S2: Large Dial View Mode (+48 clicks dialed)
        SniperVisualFixtures.solved.copy(
            displayMode = ReticleDisplayMode.LARGE_DIAL_VIEW,
            dialedElevationMil = 4.8f
        ),
        // S3: Transonic Flight Warning Active (Mach 1.15 decay)
        SniperVisualFixtures.solved.copy(
            solution = SniperVisualFixtures.solution.copy(
                remainingVelocityMach = 1.15f,
                transonicState = TransonicState.TRANSONIC
            )
        ),
        // S4: Extreme Crosswind (60 mph / 26.8 m/s at 90 deg)
        SniperVisualFixtures.solved.copy(
            windBracket = WindBracket(
                speedAverageMps = 26.8f,
                speedGustMps = 30.0f,
                directionClockHour = 3.0f,
                directionDegrees = 90.0f
            )
        ),
        // S5: Tactical Night Vision Palette (Green on AMOLED Black)
        SniperVisualFixtures.solved.copy(
            themeMode = com.eli.ballisticspec.core.model.ThemeMode.NIGHT_VISION,
            nightVisionColor = com.eli.ballisticspec.core.model.NightVisionColor.GREEN
        ),
        // S6: Stage Timer Urgent Countdown (<10s remaining)
        SniperVisualFixtures.solved.copy(stageTimerSecondsRemaining = 7, isStageTimerRunning = true),
        // S7: Out of Bounds / Elevation Solver Envelope Exceeded
        SniperUiState(
            targetInput = SniperTargetInput(distanceMeters = 500f),
            isMetric = true
        )
    )
}
