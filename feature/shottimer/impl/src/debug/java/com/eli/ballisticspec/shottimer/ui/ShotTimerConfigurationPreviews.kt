package com.eli.ballisticspec.shottimer.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerControlsBar
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerRifleCard
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerSetupBar
import com.eli.ballisticspec.shottimer.ui.history.ShotTimerHistoryScreen
import kotlinx.coroutines.flow.MutableStateFlow

@Composable
private fun TimerConfiguration(landscape: Boolean, content: @Composable () -> Unit) {
    val baseContext = LocalContext.current
    val configuration = Configuration(LocalConfiguration.current).apply {
        orientation = if (landscape) Configuration.ORIENTATION_LANDSCAPE else Configuration.ORIENTATION_PORTRAIT
    }
    val previewContext = remember(baseContext, configuration) { baseContext.createConfigurationContext(configuration) }
    CompositionLocalProvider(
        LocalContext provides previewContext,
        LocalResources provides previewContext.resources,
        LocalConfiguration provides previewContext.resources.configuration
    ) { BallisticPreviewEnvironment(darkTheme = false, content = content) }
}

@Composable
private fun StoppedReviewAtMeasuredWidth() {
    val shots = ShotTimerPreviewFixtures.shots
    val state = ShotTimerPreviewFixtures.ready(TimerState.Stopped(2320L, shots.size, shots), shots)
    TimerConfiguration(landscape = true) {
        // No screen/scaffold padding: these are the actual component constraints.
        ShotTimerStoppedReview(
            state = state, isLandscape = true, modifier = Modifier.fillMaxSize(),
            profileContent = {
                ShotTimerRifleCard(state.displayRifleName, state.displayCaliberName, state.activeProfile, onClick = {})
            },
            setupContent = {
                ShotTimerSetupBar(
                    drillPreset = state.drillPreset, operatingMode = state.operatingMode,
                    delayMode = state.delayMode, rangeEnvironment = state.rangeEnvironment,
                    sensitivityThreshold = state.sensitivityThreshold, echoLockoutMs = state.echoLockoutMs,
                    parTimeMillis = state.parTimeMillis, onOpenDrillDialog = {}, onOpenModeDialog = {},
                    onOpenDelayDialog = {}, onOpenEnvDialog = {}, onOpenSensitivityDialog = {},
                    onOpenLockoutDialog = {}, onOpenParTimeDialog = {}
                )
            },
            controls = {
                ShotTimerControlsBar(
                    timerState = state.timerState, hasRecordedSplits = true,
                    onStartClick = {}, onStopClick = {}, onResetClick = {}, onSaveClick = {}, onHitFactorClick = {}
                )
            }
        )
    }
}

@Preview(name = "Stopped review measured 839", widthDp = 839, heightDp = 600, locale = "en")
@Composable
private fun TimerReviewWidth839Preview() = StoppedReviewAtMeasuredWidth()

@Preview(name = "Stopped review measured 840", widthDp = 840, heightDp = 600, locale = "en")
@Composable
private fun TimerReviewWidth840Preview() = StoppedReviewAtMeasuredWidth()

@Preview(name = "Stopped review short font 2", widthDp = 840, heightDp = 360, locale = "en", fontScale = 2f)
@Composable
private fun TimerReviewShortLargeFontPreview() = StoppedReviewAtMeasuredWidth()

@Preview(name = "Timer recording coherent landscape", widthDp = 800, heightDp = 360, locale = "en")
@Composable
private fun TimerActiveLandscapePreview() {
    val shots = ShotTimerPreviewFixtures.shots.take(3)
    val state = ShotTimerPreviewFixtures.ready(TimerState.Recording(2500L, shots.size, shots), shots)
    TimerConfiguration(landscape = true) {
        ShotTimerScreen(
            state = state, liveRmsFlow = remember { MutableStateFlow(0.55f) },
            onAction = {}, onStartClick = {}, onOpenSensClick = {}, showSensDialog = false,
            onDismissSensDialog = {}, onShareClick = {}, onNavigateBack = {},
            onNavigateToHistory = {}, onNavigateToHitFactor = { _, _, _ -> }
        )
    }
}

@Preview(name = "History metrics large font", widthDp = 320, heightDp = 640, locale = "en", fontScale = 2f)
@Composable
private fun TimerHistoryLargeFontPreview() = TimerConfiguration(landscape = false) {
    ShotTimerHistoryScreen(ShotTimerPreviewFixtures.history, {}, {}, onNavigateToHitFactor = { _, _, _ -> })
}
