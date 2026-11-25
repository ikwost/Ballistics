package com.eli.ballisticspec.feature.sniper.ui.preview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.TruingInput
import com.eli.ballisticspec.domain.usecase.TruingMode
import com.eli.ballisticspec.domain.usecase.TruingResult
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.feature.sniper.ui.DensityAltitudeRejection
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.feature.sniper.ui.SniperHudScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import com.eli.ballisticspec.feature.sniper.ui.components.ReticleCanvasView
import com.eli.ballisticspec.feature.sniper.ui.components.CompactPrsStageStrip
import com.eli.ballisticspec.feature.sniper.ui.components.TrajectoryTruingDialog
import com.eli.ballisticspec.feature.sniper.ui.components.TrajectoryTruingResultCard
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationResultContent

/** Hand-authored presentation samples, not a solver or empirical WEZ benchmark. */
internal object SniperVisualFixtures {
    val profile = ShootingProfile(
        id = "preview-sniper-profile", title = "Preview rifle", distanceYards = 546.8066f,
        caliberName = "6.5 Creedmoor", unitSymbol = "MIL", turretIncrementName = TurretIncrement.MIL_TENTH.name,
        rifleName = "Preview rifle", bulletGrain = "140", velocityFps = "2700",
        timestampEpochMillis = 1_704_067_200_000L
    )
    val solution = SniperFiringSolution(
        elevationMil = 2f, elevationMoa = 6.87549f, dialClicksElevation = 20,
        linearDropCm = 100f, linearDropInches = 39.37008f,
        windageMilAvg = .4f, windageMoaAvg = 1.3751f, dialClicksWindageAvg = 4,
        windageMilGust = .6f, windageMoaGust = 2.06265f, dialClicksWindageGust = 6,
        flightTimeSeconds = .75f, remainingVelocityMps = 600f, remainingVelocityFps = 1968.504f,
        remainingVelocityMach = 1.763f, kineticEnergyJoules = 1632.93f,
        kineticEnergyFtLbs = 1204.37f, transonicState = TransonicState.SUPERSONIC
    )
    val reticle = ReticleDefinition(
        id = "preview-asymmetric-mil", name = "Preview MIL", type = ReticleType.MIL_DOT,
        elements = listOf(
            ReticleElement.Line(-6f, 0f, 6f, 0f), ReticleElement.Line(0f, -6f, 0f, 6f),
            ReticleElement.Line(2f, -.3f, 2f, .3f), ReticleElement.Dot(3f, 1f),
            ReticleElement.Label("2", 2f, -.6f), ReticleElement.Label("4", .4f, 4f)
        )
    )
    val sampleStageTargets = listOf(
        StageTarget(id = "T1", name = "T1: 350m", distanceMeters = 350f),
        StageTarget(id = "T2", name = "T2: 500m", distanceMeters = 500f),
        StageTarget(id = "T3", name = "T3: 650m", distanceMeters = 650f)
    )
    val solved = SniperUiState(
        activeProfile = profile, targetInput = SniperTargetInput(distanceMeters = 500f),
        isMetric = true, solution = solution, selectedReticle = reticle,
        reticleDefinitions = listOf(reticle), windBracket = WindBracket(speedAverageMps = 3f, speedGustMps = 4.5f)
    )
    val rangeTargets = listOf(
        RangeCardTarget(id = "preview-range-500", name = "T2", distanceMeters = 500f, solution = solution)
    )
    val wez = WezSimulationResult(
        totalRounds = 20, hitsCount = 16, hitProbabilityPercent = 80f, dangerSpaceMeters = 20f,
        primaryMissFactor = WezVarianceDriver.WIND.token, elevationSpreadCm = 40f, windageSpreadCm = 60f,
        impactCoordinatesPacked = floatArrayOf(
            -3f, -2f, 1f, 3f, 2f, -4f, 0f, 1f, -5f, 3f, 6f, 2f, -1f, -5f, 4f, 4f,
            -7f, -3f, 7f, 1f, 0f, 7f, 2f, -7f, -10f, 2f, 10f, -2f, 1f, 12f, -1f, -12f,
            -30f, 0f, 30f, 0f, 0f, -20f, 0f, 20f
        ),
        wilsonInterval = WilsonConfidenceInterval(80f, 58.4f, 91.9f, 16.75f),
        ellipse50 = WezConfidenceEllipse(6f, 4f, 15f, 50),
        ellipse90 = WezConfidenceEllipse(18f, 12f, 15f, 90),
        horizontalPareto = HorizontalParetoBreakdown(windSpeedPercent = 60f, windAnglePercent = 15f, cantPercent = 5f, riflePrecisionPercent = 15f, azimuthCoriolisPercent = 5f),
        verticalPareto = VerticalParetoBreakdown(rangeErrorPercent = 35f, muzzleVelocityPercent = 25f, aerodynamicJumpPercent = 5f, dragFactorPercent = 10f, temperaturePercent = 5f, pressurePercent = 5f, inclinationPercent = 5f, riflePrecisionPercent = 10f)
    )
}

@Composable
internal fun SniperVisualScreen(
    state: SniperUiState,
    dark: Boolean = false,
    nightVision: Boolean = false,
    nightVisionPalette: com.eli.ballisticspec.core.designsystem.ui.theme.BallisticNightVisionPalette =
        com.eli.ballisticspec.core.designsystem.ui.theme.BallisticNightVisionPalette.RED
) {
    BallisticPreviewEnvironment(
        darkTheme = dark,
        nightVision = nightVision,
        nightVisionPalette = nightVisionPalette
    ) {
        SniperHudScreen(uiState = state, onAction = {}, onNavigateBack = {}, onOpenDrawer = {})
    }
}

@Preview(name = "Sniper solved reticle", widthDp = 360, heightDp = 1100, locale = "en")
@Composable
private fun SniperSolvedPreview() = SniperVisualScreen(SniperVisualFixtures.solved)

@Preview(name = "Sniper transonic warning", widthDp = 360, heightDp = 1100, locale = "en")
@Composable
private fun SniperTransonicPreview() = SniperVisualScreen(SniperVisualFixtures.solved.copy(solution = SniperVisualFixtures.solution.copy(transonicState = TransonicState.TRANSONIC, remainingVelocityMach = 1.1f, remainingVelocityMps = 374.3f, remainingVelocityFps = 1228.0184f, kineticEnergyJoules = 635.45f, kineticEnergyFtLbs = 468.68f)))

@Preview(name = "Sniper turret dial", widthDp = 360, heightDp = 1100, locale = "en")
@Composable
private fun SniperDialPreview() = SniperVisualScreen(SniperVisualFixtures.solved.copy(displayMode = ReticleDisplayMode.LARGE_DIAL_VIEW))

@Preview(name = "Sniper range card", widthDp = 360, heightDp = 1100, locale = "en")
@Composable
internal fun SniperRangeCardPreview() = SniperVisualScreen(SniperVisualFixtures.solved.copy(displayMode = ReticleDisplayMode.RANGE_CARD_VIEW, rangeCardTargets = SniperVisualFixtures.rangeTargets, activeTargetId = "preview-range-500", wezSimulationResult = SniperVisualFixtures.wez))

// Weather loading/error live in the atmosphere sheet; see SniperWeatherPreviews.kt for real witnesses.

@Preview(name = "Sniper density altitude rejection", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SniperDensityAltitudeRejectedPreview() = SniperVisualScreen(SniperVisualFixtures.solved.copy(showDensityAltitudeDialog = true, densityAltitudeRejection = DensityAltitudeRejection.UnsupportedCombination))

@Preview(name = "Sniper night vision", widthDp = 360, heightDp = 1100, locale = "en")
@Composable
private fun SniperNightVisionPreview() = SniperVisualScreen(
    SniperVisualFixtures.solved.copy(themeMode = com.eli.ballisticspec.core.model.ThemeMode.NIGHT_VISION),
    dark = true,
    nightVision = true
)

@Composable
private fun CountdownPreview(seconds: Int?, running: Boolean) {
    BallisticPreviewEnvironment(darkTheme = false, fullScreen = false) {
        CompactPrsStageStrip(SniperVisualFixtures.sampleStageTargets, "T2", seconds, running, {}, {}, {})
    }
}
@Preview(name = "Countdown absent defaults to 90", widthDp = 600, heightDp = 72, locale = "en")
@Composable
private fun SniperCountdownAbsentPreview() = CountdownPreview(null, false)
@Preview(name = "Countdown running 60 seconds", widthDp = 600, heightDp = 72, locale = "en")
@Composable
private fun SniperCountdownRunningPreview() = CountdownPreview(60, true)
@Preview(name = "Countdown urgent 10 seconds", widthDp = 600, heightDp = 72, locale = "en")
@Composable
private fun SniperCountdownUrgentPreview() = CountdownPreview(10, true)
@Preview(name = "Countdown zero running", widthDp = 600, heightDp = 72, locale = "en")
@Composable
private fun SniperCountdownZeroPreview() = CountdownPreview(0, true)
@Preview(name = "Countdown stopped 10 seconds", widthDp = 600, heightDp = 72, locale = "en")
@Composable
private fun SniperCountdownStoppedPreview() = CountdownPreview(10, false)

@Composable
private fun FixedReticlePreview(rtl: Boolean) {
    BallisticPreviewEnvironment(darkTheme = true) {
        CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            ReticleCanvasView(SniperVisualFixtures.reticle, SniperVisualFixtures.solution, modifier = Modifier.fillMaxSize(), illuminationMode = ReticleIlluminationMode.RED)
        }
    }
}
@Preview(name = "Reticle fixed physical coordinates", widthDp = 480, heightDp = 480, locale = "en")
@Composable
private fun SniperReticleFixedPreview() = FixedReticlePreview(false)
@Preview(name = "Reticle fixed physical coordinates RTL", widthDp = 480, heightDp = 480, locale = "ar")
@Composable
private fun SniperReticleRtlPreview() = FixedReticlePreview(true)

@Composable
private fun WezResultPreview(tab: Int) {
    BallisticPreviewEnvironment(darkTheme = false) {
        WezSimulationResultContent(SniperVisualFixtures.wez, tab, Modifier.fillMaxWidth().padding(16.dp))
    }
}
@Preview(name = "WEZ results scatter", widthDp = 480, heightDp = 520, locale = "en")
@Composable
private fun SniperWezScatterPreview() = WezResultPreview(0)
@Preview(name = "WEZ results horizontal variance", widthDp = 480, heightDp = 520, locale = "en")
@Composable
private fun SniperWezHorizontalPreview() = WezResultPreview(1)
@Preview(name = "WEZ results vertical variance", widthDp = 480, heightDp = 560, locale = "en")
@Composable
private fun SniperWezVerticalPreview() = WezResultPreview(2)

@Preview(name = "Truing inputs", widthDp = 600, heightDp = 900, locale = "en")
@Composable
private fun SniperTruingInputsPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        TrajectoryTruingDialog(SniperVisualFixtures.profile, 500f, TurretIncrement.MIL_TENTH, remember { ValidateTrajectoryTruingUseCase() }, {}, { _, _ -> }, { _, _ -> })
    }
}
@Preview(name = "Truing accepted result", widthDp = 480, heightDp = 680, locale = "en")
@Composable
private fun SniperTruingResultsPreview() {
    val profile = SniperVisualFixtures.profile
    val input = remember { TruingInput(profile, 500f, observedElevationClicks = 40) }
    val result = remember { TruingResult(2700f, 2650f, 822.96f, 807.72f, .243f, .243f, -50f, 0f, 4f, 4f, true) }
    BallisticPreviewEnvironment(darkTheme = false) {
        TrajectoryTruingResultCard(result, TruingMode.MUZZLE_VELOCITY, "500.0", 40, profile, TurretIncrement.MIL_TENTH, input, { _, _ -> }, { _, _ -> }, {}, Modifier.padding(16.dp))
    }
}
