package com.eli.ballisticspec.feature.hitfactor.ui.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorUiState

class HitFactorUiStateProvider : PreviewParameterProvider<HitFactorUiState> {
    override val values: Sequence<HitFactorUiState> = sequenceOf(
        // S1: Major Power Factor Clean Match
        HitFactorUiState.Ready(
            score = HitFactorScore(
                aHits = 18,
                cHits = 4,
                dHits = 0,
                misses = 0,
                noShoots = 0,
                procedurals = 0,
                stageTimeSeconds = 14.28,
                powerFactor = ScoringPowerFactor.MAJOR
            ),
            rawTimeString = "14.28"
        ),
        // S2: Minor Power Factor Match
        HitFactorUiState.Ready(
            score = HitFactorScore(
                aHits = 12,
                cHits = 8,
                dHits = 2,
                misses = 1,
                noShoots = 1,
                procedurals = 0,
                stageTimeSeconds = 16.50,
                powerFactor = ScoringPowerFactor.MINOR
            ),
            rawTimeString = "16.50"
        ),
        // S3: Penalty Heavy Match
        HitFactorUiState.Ready(
            score = HitFactorScore(
                aHits = 2,
                cHits = 1,
                dHits = 0,
                misses = 8,
                noShoots = 3,
                procedurals = 2,
                stageTimeSeconds = 22.10
            ),
            rawTimeString = "22.10"
        ),
        // S4: Division by Zero Safety Guard (Time = 0.00s)
        HitFactorUiState.Ready(
            score = HitFactorScore(aHits = 10, stageTimeSeconds = 0.0),
            rawTimeString = "0.00"
        ),
        // S5: Negative Raw Points Clamped to 0.0000 HF
        HitFactorUiState.Ready(
            score = HitFactorScore(
                aHits = 0,
                cHits = 0,
                dHits = 0,
                misses = 10,
                noShoots = 5,
                procedurals = 2,
                stageTimeSeconds = 12.00
            ),
            rawTimeString = "12.00"
        ),
        // S6: Loading State
        HitFactorUiState.Loading
    )
}
