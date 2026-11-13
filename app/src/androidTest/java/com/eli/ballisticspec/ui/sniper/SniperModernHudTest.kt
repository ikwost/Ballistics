package com.eli.ballisticspec.ui.sniper

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.*
import com.eli.ballisticspec.feature.sniper.ui.components.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class SniperModernHudTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)
    private fun solution() = SniperFiringSolution(
        elevationMil = 1f, elevationMoa = 3.4f, dialClicksElevation = 10,
        linearDropCm = 10f, linearDropInches = 4f,
        windageMilAvg = 2f, windageMoaAvg = 6.8f, dialClicksWindageAvg = 20,
        windageMilGust = 3f, windageMoaGust = 10.2f, dialClicksWindageGust = 30,
        flightTimeSeconds = 1.2f, remainingVelocityMps = 700f, remainingVelocityFps = 2300f,
        remainingVelocityMach = 2f, kineticEnergyJoules = 2000f, kineticEnergyFtLbs = 1500f,
        transonicState = TransonicState.SUPERSONIC
    )

    @Test fun signedHoldsRespectActiveUnitAndRemainPhysicalInRtl() {
        val current = mutableStateOf(solution())
        val rtl = mutableStateOf(false)
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl.value) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                MaterialTheme { TacticalHeroDopeCard(current.value, true) }
            }
        }
        for (isRtl in listOf(false, true)) for (mil in listOf(true, false)) for (sign in listOf(-1f, 0f, 1f)) {
            val fixture = solution().copy(
                elevationMil = sign, elevationMoa = sign * 3.4f,
                windageMilAvg = sign * 2f, windageMoaAvg = sign * 6.8f,
                isMilOptic = mil,
                turretIncrement = if (mil) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER
            )
            rule.runOnIdle { rtl.value = isRtl; current.value = fixture }
            val upDown = when { sign > 0 -> text(R.string.sniper_direction_up_short); sign < 0 -> text(R.string.sniper_direction_down_short); else -> "" }
            val leftRight = when { sign > 0 -> text(R.string.sniper_direction_left_short); sign < 0 -> text(R.string.sniper_direction_right_short); else -> "" }
            val unit = if (mil) "MIL" else "MOA"
            val elev = context.getString(R.string.sniper_turret_hold_format, upDown,
                "${"%.1f".format(Locale.US, kotlin.math.abs(fixture.activeElevationAngle))} $unit")
            val wind = context.getString(R.string.sniper_turret_hold_format, leftRight,
                "${"%.1f".format(Locale.US, kotlin.math.abs(fixture.activeWindageAvgAngle))} $unit")
            rule.onAllNodesWithText(elev).assertCountEquals(if (elev == wind) 2 else 1)
            rule.onAllNodesWithText(wind).assertCountEquals(if (elev == wind) 2 else 1)
        }
    }

    @Test fun unavailableAndRunningSimulationAreDisabledAndRecover() {
        val tof = mutableStateOf<Float?>(null)
        val running = mutableStateOf(false)
        var triggers = 0
        rule.setContent { MaterialTheme { TacticalFireEngagementBar(tof.value, running.value, { triggers++ }, Modifier.testTag("fire")) } }
        rule.onNodeWithTag("fire").assertIsNotEnabled()
        rule.onNodeWithText("0.00", substring = true).assertDoesNotExist()
        rule.runOnIdle { tof.value = 1.2f }
        rule.onNodeWithTag("fire").assertIsEnabled().performClick()
        rule.runOnIdle { assertEquals(1, triggers); running.value = true }
        rule.onNodeWithTag("fire").assertIsNotEnabled()
        rule.runOnIdle { running.value = false; tof.value = null }
        rule.onNodeWithTag("fire").assertIsNotEnabled()
    }

    @Test fun gustDialDirectionIsIndependentOfAverageDirection() {
        rule.setContent {
            MaterialTheme {
                TacticalHeroDopeCard(solution().copy(dialDirectionWindage = HorizontalDirection.LEFT,
                    dialClicksWindageAvg = -1, dialClicksWindageGust = 1), true)
            }
        }
        rule.onNodeWithText(context.getString(R.string.sniper_gust_clicks_format,
            text(R.string.sniper_direction_right_short), 1)).assertExists()
        rule.onNodeWithText(context.getString(R.string.sniper_gust_clicks_format,
            text(R.string.sniper_direction_left_short), 1)).assertDoesNotExist()
    }

    @Test fun opticModesExposeSelection() {
        val state = mutableStateOf(SniperUiState())
        rule.setContent {
            MaterialTheme {
                TacticalOpticContainer(state.value, true, {
                    if (it is SniperUiAction.SetDisplayMode) state.value = state.value.copy(displayMode = it.mode)
                }, {})
            }
        }
        rule.onNodeWithText(text(R.string.sniper_mode_reticle)).assertIsSelected()
        rule.onNodeWithText(text(R.string.sniper_mode_turrets)).performClick().assertIsSelected()
        rule.onNodeWithText(text(R.string.sniper_mode_reticle)).assertIsNotSelected()
        rule.onNodeWithText(text(R.string.sniper_mode_table)).performClick().assertIsSelected()
    }

    @Test fun constrainedHudKeepsViewerAndDeckReachable() {
        val state = mutableStateOf(SniperUiState(solution = solution(), stageTargets = emptyList()))
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                MaterialTheme {
                    Box(Modifier.size(320.dp, 640.dp)) {
                        SniperHudScreen(state.value, {
                            if (it is SniperUiAction.ToggleViewerExpanded) state.value = state.value.copy(isViewerExpanded = !state.value.isViewerExpanded)
                            if (it is SniperUiAction.SetViewerExpanded) state.value = state.value.copy(isViewerExpanded = it.expanded)
                        }, {})
                    }
                }
            }
        }
        rule.onNodeWithContentDescription(text(R.string.sniper_expand_viewer_cd)).performScrollTo().performClick()
        rule.onNodeWithContentDescription(text(R.string.sniper_collapse_viewer_cd)).performScrollTo().assertIsDisplayed().performClick()
        rule.onNodeWithText(text(R.string.sniper_target_range_tab)).performScrollTo().assertIsDisplayed()
    }

    @Test fun rangeKeypadDraftSurvivesSavedInstanceRestoration() {
        val restoration = StateRestorationTester(rule)
        var applied: Float? = null
        restoration.setContent {
            MaterialTheme { RangeInputBottomSheet(500f, true, {}, { applied = it }) }
        }
        rule.onNodeWithText(text(R.string.range_key_clear)).performScrollTo().performClick()
        rule.onNodeWithText("4").performScrollTo().performClick()
        rule.onNodeWithText("2").performScrollTo().performClick()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("42").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText(text(R.string.range_apply_distance)).performScrollTo().performClick()
        rule.runOnIdle { assertEquals(42f, applied) }
    }

    @Test fun pendingTargetDraftSurvivesLayoutBranchChangeAndRestoration() {
        val wide = mutableStateOf(false)
        val restoration = StateRestorationTester(rule)
        restoration.setContent {
            MaterialTheme {
                Box(Modifier.requiredSize(if (wide.value) 840.dp else 320.dp, 640.dp)) {
                    SniperHudScreen(SniperUiState(displayMode = ReticleDisplayMode.RANGE_CARD_VIEW,
                        isViewerExpanded = true, stageTargets = emptyList()), {}, {})
                }
            }
        }
        rule.onNodeWithText(text(R.string.range_add_target)).performClick()
        rule.onNodeWithText(text(R.string.range_target_name)).performTextReplacement("Pending target")
        rule.runOnIdle { wide.value = true }
        rule.onNodeWithText("Pending target").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Pending target").assertExists()
    }
}
