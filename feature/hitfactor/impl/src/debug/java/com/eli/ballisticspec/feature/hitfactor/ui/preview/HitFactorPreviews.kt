package com.eli.ballisticspec.feature.hitfactor.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.domain.usecase.TacticalBreakEvenAnalysis
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorContent
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorUiState

/** Fixed scoring samples; model-derived display values, with no ViewModel or domain use-case execution. */
internal object HitFactorPreviewFixtures {
    val default = HitFactorUiState.Ready(score = HitFactorScore(stageTimeSeconds = 5.0), rawTimeString = "5.00")
    val minor = default.copy(
        score = HitFactorScore(aHits = 8, cHits = 3, dHits = 1, stageTimeSeconds = 5.2),
        rawTimeString = "5.20"
    )
    val major = minor.copy(score = minor.score.copy(powerFactor = ScoringPowerFactor.MAJOR))
    val penalties = minor.copy(score = minor.score.copy(misses = 1, noShoots = 1, procedurals = 1))
    val transferred = HitFactorUiState.Ready(
        score = HitFactorScore(aHits = 6, stageTimeSeconds = 2.32), rawTimeString = "2.32",
        initialShotsCount = 6, initialTimerSeconds = 2.32, sessionId = "preview-timer-session"
    )
}

@Composable
internal fun HitFactorPreview(state: HitFactorUiState, dark: Boolean = false) {
    BallisticPreviewEnvironment(darkTheme = dark) {
        HitFactorContent(state = state, onAction = {}, onNavigateBack = {}, onShare = {})
    }
}

@Preview(name = "Hit factor - loading", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorLoadingPreview() = HitFactorPreview(HitFactorUiState.Loading)

@Preview(name = "Hit factor - default", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorDefaultPreview() = HitFactorPreview(HitFactorPreviewFixtures.default)

@Preview(name = "Hit factor - Minor populated", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorMinorPreview() = HitFactorPreview(HitFactorPreviewFixtures.minor)

@Preview(name = "Hit factor - Major populated dark", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorMajorPreview() = HitFactorPreview(HitFactorPreviewFixtures.major, dark = true)

@Preview(name = "Hit factor - Major populated light", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorMajorLightPreview() = HitFactorPreview(HitFactorPreviewFixtures.major, dark = false)

@Preview(name = "Hit factor - expanded analysis", widthDp = 360, heightDp = 1400, locale = "en")
@Composable
private fun HitFactorExpandedAnalysisPreview() = HitFactorPreview(
    HitFactorPreviewFixtures.minor.copy(
        isTacticalExpanded = true,
        tacticalAnalysis = TacticalBreakEvenAnalysis(
            hitFactor = 9.615,
            powerFactor = ScoringPowerFactor.MINOR,
            cToABreakEvenSeconds = 0.208,
            missMakeupBreakEvenSeconds = 0.520,
            majorVsMinorDeltaPoints = 4,
            majorVsMinorDeltaHitFactor = 0.769
        )
    )
)

@Preview(name = "Hit factor - penalties", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorPenaltiesPreview() = HitFactorPreview(HitFactorPreviewFixtures.penalties)

@Preview(name = "Hit factor - zero time", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorZeroTimePreview() = HitFactorPreview(
    HitFactorPreviewFixtures.minor.copy(score = HitFactorPreviewFixtures.minor.score.copy(stageTimeSeconds = 0.0), rawTimeString = "0.00")
)

@Preview(name = "Hit factor - partial time draft", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorPartialTimePreview() = HitFactorPreview(HitFactorPreviewFixtures.minor.copy(rawTimeString = "."))

@Preview(name = "Hit factor - transferred timer", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun HitFactorTransferredTimerPreview() = HitFactorPreview(HitFactorPreviewFixtures.transferred)

@BallisticThemePreviews
@Composable
private fun HitFactorScreen_StateMatrix_Preview(
    @PreviewParameter(HitFactorUiStateProvider::class) state: HitFactorUiState
) {
    BallisticPreviewEnvironment {
        HitFactorContent(state = state, onAction = {}, onNavigateBack = {}, onShare = {})
    }
}
