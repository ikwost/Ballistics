package com.eli.ballisticspec.ui.shottimer

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.shottimer.ui.components.ProfileSelectionDialog
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerDialogs
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiState
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiAction
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShotTimerProfileMassUnitsTest {
    @get:Rule val rule = createComposeRule()
    private var unit by mutableStateOf(BulletWeightUnit.GRAMS)
    private var profile by mutableStateOf(ShootingProfile(id = "readout", title = "Precision rifle 168 gr", rifleName = "Rifle",
        caliberName = "308 title", distanceYards = 100f, unitSymbol = "in", turretIncrementName = "1/4 MOA", bulletGrain = "168", velocityFps = "2800"))
    private val selections = mutableListOf<ShootingProfile>()
    private var dismissals = 0
    private fun show(viaDialogs: Boolean = false) {
        rule.setContent { MaterialTheme {
            if (viaDialogs) {
                ShotTimerDialogs(
                    state = ShotTimerUiState.Ready(TimerState.Idle, null, null, null, false,
                        availableProfiles = persistentListOf(profile), sensitivityThreshold = .8f, echoLockoutMs = 100,
                        delayMode = StartDelayMode.INSTANT_0S, parTimeMillis = null, rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
                        operatingMode = TimerOperatingMode.LIVE_FIRE, highVisHud = false, splits = persistentListOf(),
                        metrics = CalculateShotSplitsUseCase.SplitMetrics(0, 0, 0, 0, 0), bulletWeightUnit = unit),
                    liveRmsFlow = MutableStateFlow(0f), showProfileDialog = true, showDrillDialog = false,
                    showSaveDialog = false, showDelayDialog = false, showModeDialog = false, showEnvDialog = false,
                    showSensDialog = false, showLockoutDialog = false, showParDialog = false,
                    onDismissProfileDialog = { dismissals++ }, onDismissDrillDialog = {}, onDismissSaveDialog = {},
                    onDismissDelayDialog = {}, onDismissModeDialog = {}, onDismissEnvDialog = {},
                    onDismissSensDialog = {}, onDismissLockoutDialog = {}, onDismissParDialog = {},
                    onAction = { if (it is ShotTimerUiAction.SelectProfile) selections += it.profile })
            } else {
                ProfileSelectionDialog(persistentListOf(profile), null, {}, { _, _ -> },
                    { selections += it }, {}, bulletWeightUnit = unit, onDismiss = { dismissals++ })
            }
        } }
        rule.onNodeWithText("Profiles (1)").performClick()
    }
    @Test fun savedProfileMassUsesGramsWhileNamesRemainExact() {
        show(); rule.onNodeWithText("308 title • 10.89 g").assertExists()
        rule.onNodeWithText("Precision rifle 168 gr").assertExists()
    }
    @Test fun reactiveUnitAndProfileChangesNeverSelectOrRewriteAndClickReturnsExactObject() {
        show(); rule.onNodeWithText("308 title • 10.89 g").assertExists()
        rule.runOnIdle { unit = BulletWeightUnit.GRAINS }
        rule.onNodeWithText("308 title • 168 gr").assertExists()
        rule.runOnIdle { profile = profile.copy(bulletGrain = "62", title = "Unchanged 62 gr name"); unit = BulletWeightUnit.GRAMS }
        rule.onNodeWithText("308 title • 4.02 g").assertExists()
        rule.runOnIdle { assertTrue(selections.isEmpty()); assertEquals(0, dismissals); assertEquals("62", profile.bulletGrain) }
        rule.onNodeWithText("Unchanged 62 gr name").performClick()
        rule.runOnIdle { assertSame(profile, selections.single()); assertEquals(1, dismissals) }
    }
    @Test fun blankAndInvalidLegacyMassRemainVisibleWithoutInventingValidMass() {
        show()
        for (raw in listOf("", "oops", "NaN", "Infinity", "-1", "0", ".5", "1001")) {
            rule.runOnIdle { profile = profile.copy(bulletGrain = raw) }
            rule.onNodeWithText("308 title • $raw gr").assertExists()
            rule.runOnIdle { assertEquals(raw, profile.bulletGrain); assertTrue(selections.isEmpty()) }
        }
    }
    @Test fun dialogsPassReactiveReadyUnitAndExactSelectionPayload() {
        show(viaDialogs = true)
        rule.onNodeWithText("308 title • 10.89 g").assertExists()
        rule.runOnIdle { unit = BulletWeightUnit.GRAINS }
        rule.onNodeWithText("308 title • 168 gr").assertExists()
        rule.onNodeWithText(profile.title).performClick()
        rule.runOnIdle { assertSame(profile, selections.single()); assertEquals(1, dismissals) }
    }
}
