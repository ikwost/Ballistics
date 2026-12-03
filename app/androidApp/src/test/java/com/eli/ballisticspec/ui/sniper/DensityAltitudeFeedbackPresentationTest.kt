package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.feature.sniper.ui.*
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.components.DensityAltitudeDialog
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DensityAltitudeFeedbackPresentationTest {
    @get:Rule val rule = createComposeRule()
    @Test fun externalAtmosphereAndUnitsDoNotReplaceOpenDraftAndReopenUsesLatest() {
        val initial = mutableStateOf(0f to 20f)
        val visible = mutableStateOf(true)
        val metric = mutableStateOf(false)
        val applied = mutableListOf<Pair<Float,Float>>()
        rule.setContent { MaterialTheme { if(visible.value) DensityAltitudeDialog(
            initial.value.first, initial.value.second, onDismiss = { visible.value = false },
            onApply = { da,t -> applied.add(da to t) },
            temperatureUnit = if(metric.value) TemperatureUnit.CELSIUS else TemperatureUnit.FAHRENHEIT,
            altitudeUnit = if(metric.value) AltitudeUnit.METERS else AltitudeUnit.FEET)
        } }
        val sliders = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress) and hasAnyAncestor(isDialog()))
        sliders[0].performSemanticsAction(SemanticsActions.SetProgress) { it(10000f) }
        sliders[1].performSemanticsAction(SemanticsActions.SetProgress) { it(30f) }
        rule.runOnIdle { initial.value = 2000f to 10f; metric.value = true }
        rule.onNodeWithText("3048 m").assertExists()
        rule.onNodeWithText("30\u00B0C").assertExists()
        rule.onNodeWithText("Apply to Environment").performClick()
        rule.runOnIdle { assertEquals(listOf(3048f to 30f), applied) }
        rule.onNodeWithText("Cancel").performClick()
        rule.runOnIdle { visible.value = true }
        rule.onNodeWithText("610 m").assertExists()
        rule.onNodeWithText("10\u00B0C").assertExists()
    }
    @Test fun nonfiniteFlagsSurviveExternalUpdatesUntilEachAffectedSliderEdited() {
        val initial = mutableStateOf(Float.NaN to Float.POSITIVE_INFINITY)
        rule.setContent { MaterialTheme { DensityAltitudeDialog(initial.value.first,initial.value.second,
            onDismiss = {}, onApply = { _,_ -> }) } }
        rule.onNodeWithText("Apply to Environment").assertIsNotEnabled()
        rule.runOnIdle { initial.value = 2000f to 10f }
        rule.onNodeWithText("Apply to Environment").assertIsNotEnabled()
        val sliders = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress) and hasAnyAncestor(isDialog()))
        sliders[0].performSemanticsAction(SemanticsActions.SetProgress) { it(1000f) }
        rule.onNodeWithText("Apply to Environment").assertIsNotEnabled()
        rule.onNodeWithText("Adjust the density altitude and temperature sliders before applying.").assertExists()
        sliders[1].performSemanticsAction(SemanticsActions.SetProgress) { it(20f) }
        rule.onNodeWithText("Apply to Environment").assertIsEnabled()
        rule.onNodeWithText("Adjust the density altitude and temperature sliders before applying.").assertDoesNotExist()
    }
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun actualHudRejectEditRetry() {
        val dispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            val observe = mockk<ObserveActiveProfileUseCase>()
            val sensors = mockk<DeviceSensorRepository>()
            val calculate = mockk<CalculateSniperSolutionUseCase>()
            val solution = mockk<SniperFiringSolution>(relaxed = true)
            every { observe() } returns flowOf(null)
            every { sensors.observeSensors() } returns emptyFlow()
            coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any()) } returns solution
            val vm = SniperViewModel(observe, calculate, GetReticleDefinitionsUseCase(), sensors,
                mockk(relaxed = true), dispatcher)
            dispatcher.scheduler.advanceUntilIdle()
            vm.onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
            val context = ApplicationProvider.getApplicationContext<Context>()
            val title = context.getString(R.string.sniper_da_tool_title)
            val apply = context.getString(R.string.sniper_da_apply_to_environment)
            val rejected = context.getString(R.string.sniper_da_error_unsupported_combination)
            rule.setContent {
                val state by vm.uiState.collectAsState()
                MaterialTheme { SniperHudScreen(state, vm::onAction, {}) }
            }
            val sliders = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress) and hasAnyAncestor(isDialog()))
            sliders[0].performSemanticsAction(SemanticsActions.SetProgress) { it(-2000f) }
            sliders[1].performSemanticsAction(SemanticsActions.SetProgress) { it(50f) }
            val before = vm.uiState.value
            clearMocks(calculate, answers = false)
            rule.onNodeWithText(apply).performClick()
            rule.onNodeWithText(title).assertExists()
            rule.onNodeWithText(rejected).assertExists()
            rule.runOnIdle {
                dispatcher.scheduler.advanceUntilIdle()
                assertEquals(before.copy(densityAltitudeRejection = DensityAltitudeRejection.UnsupportedCombination), vm.uiState.value)
                assertSame(before.solution, vm.uiState.value.solution)
            }
            coVerify(exactly = 0) { calculate.invoke(profile = any(), zeroConditions = any(),
                currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
            sliders[0].performSemanticsAction(SemanticsActions.SetProgress) { it(10000f) }
            rule.onNodeWithText(rejected).assertDoesNotExist()
            rule.onNodeWithText(title).assertExists()
            rule.onNodeWithText(apply).performClick()
            rule.runOnIdle { dispatcher.scheduler.advanceUntilIdle() }
            rule.onNodeWithText(title).assertDoesNotExist()
            rule.runOnIdle {
                assertFalse(vm.uiState.value.showDensityAltitudeDialog)
                assertNull(vm.uiState.value.densityAltitudeRejection)
                assertEquals(3048f, vm.uiState.value.atmosphere.densityAltitudeMeters, 0.02f)
                assertEquals(50f, vm.uiState.value.atmosphere.temperatureCelsius, 0f)
            }
            coVerify(exactly = 1) { calculate.invoke(profile = any(), zeroConditions = any(),
                currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
        } finally { Dispatchers.resetMain() }
    }
    @Test fun actualHudVmRejectEditRetryDismissesOnlyOnSuccess() = actualHudRejectEditRetry()
    @Test @Config(sdk = [34], qualifiers = "fr-w400dp-h1400dp")
    fun actualHudVmUsesLocalizedRejectionAndApply() = actualHudRejectEditRetry()
}
