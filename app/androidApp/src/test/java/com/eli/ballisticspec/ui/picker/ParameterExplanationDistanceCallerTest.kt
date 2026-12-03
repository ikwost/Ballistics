package com.eli.ballisticspec.ui.picker

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.components.BallisticDistanceSection
import com.eli.ballisticspec.ui.target.components.BallisticParametersRow
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction
import com.eli.ballisticspec.ui.ballistics.*
import com.eli.ballisticspec.ui.ballistics.components.*
import com.eli.ballisticspec.ui.settings.SettingsUiAction
import com.eli.ballisticspec.ui.settings.components.SettingsUnitsCard
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Actual component callbacks; controlled state is not a ViewModel or repository proof. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ParameterExplanationDistanceCallerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private enum class Attachment { FAVORITES_TARGET, FAVORITES_ZERO, TARGET_TARGET, TARGET_ZERO, TABLE_ADD, TABLE_ZERO }
    private val events = mutableListOf<Any>()
    private fun label(a: Attachment) = when(a) {
        Attachment.FAVORITES_TARGET, Attachment.TARGET_TARGET -> "Target Distance"
        Attachment.FAVORITES_ZERO, Attachment.TARGET_ZERO -> "Optic Zero Distance"
        Attachment.TABLE_ADD -> rule.activity.getString(R.string.add_distance)
        Attachment.TABLE_ZERO -> "Zero Distance"
    }
    private fun mount(a: Attachment, unit: DistanceUnit, initial: Float = 100f) {
        val system = if(unit == DistanceUnit.METERS) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL
        val params = BallisticTrajectoryParams(unitSystem = system, zeroDistance = initial)
        rule.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            when(a) {
                Attachment.FAVORITES_TARGET, Attachment.FAVORITES_ZERO -> BallisticDistanceSection(
                    UnitConverterUtil.formatWholeOrDecimal(initial), { events.add("target:$it") }, unit,
                    UnitConverterUtil.formatWholeOrDecimal(initial), { events.add("zero:$it") })
                Attachment.TARGET_TARGET, Attachment.TARGET_ZERO -> BallisticParametersRow(
                    AnalysisMode.SET_AIM_POINT, TargetCalibration(distanceUnit = unit, distanceValue = initial, zeroDistanceValue = initial),
                    onAction = events::add)
                Attachment.TABLE_ZERO -> BallisticTableSetupCard(params, events::add)
                Attachment.TABLE_ADD -> BallisticCustomDistanceSection(BallisticTableUiState.Success(params,
                    BallisticTrajectoryResult(params, emptyList(), nearZeroDistance = null, farZeroDistance = 100f,
                        apexDistance = 0f, apexHeightDeviation = 0f)), events::add)
            }
        } } }
        rule.waitForIdle()
    }
    private fun open(a: Attachment) {
        when(a) {
            Attachment.FAVORITES_TARGET, Attachment.FAVORITES_ZERO, Attachment.TABLE_ZERO ->
                rule.onNode(hasContentDescription("${label(a)}:", substring = true)).performScrollTo().performClick()
            else -> rule.onNode(hasText(label(a), substring = true) and hasClickAction()).performScrollTo().performClick()
        }
        rule.waitForIdle()
    }
    private fun expected(a: Attachment, value: Float): List<Any> = when(a) {
        Attachment.FAVORITES_TARGET -> listOf("target:${value.toInt()}")
        Attachment.FAVORITES_ZERO -> listOf("zero:${value.toInt()}")
        Attachment.TARGET_TARGET -> listOf(TargetAnalysisUiAction.UpdateDistance(value))
        Attachment.TARGET_ZERO -> listOf(TargetAnalysisUiAction.UpdateZeroDistance(value))
        Attachment.TABLE_ZERO -> listOf(BallisticTableUiAction.UpdateZeroDistance(value))
        Attachment.TABLE_ADD -> listOf(BallisticTableUiAction.UpdateCustomDistanceInput(UnitConverterUtil.formatWholeOrDecimal(value)), BallisticTableUiAction.AddCustomDistance)
    }
    private fun education(a: Attachment, unit: DistanceUnit) {
        mount(a, unit); open(a)
        rule.onNodeWithContentDescription("Parameter Explanation").performClick()
        rule.onNodeWithText(rule.activity.getString(R.string.section_what_is_it)).assertExists()
        rule.onNodeWithText(rule.activity.getString(R.string.section_how_it_influences)).assertExists()
        rule.onNodeWithText(rule.activity.getString(R.string.section_recommended_tips)).assertExists()
        // Capture withdrawal result but continue through the real back/select path first.
        val active = rule.onAllNodesWithText(rule.activity.getString(R.string.section_active_specs)).fetchSemanticsNodes().size
        rule.onNodeWithContentDescription("Back to list").performClick()
        rule.onNodeWithText("Select").performClick()
        rule.waitForIdle()
        assertEquals(expected(a, 100f), events)
        assertEquals("Authorized withdrawal policy: active specs absent", 0, active)
    }
    private fun preset(a: Attachment, unit: DistanceUnit) {
        mount(a, unit); open(a)
        rule.onNodeWithText("Select").performClick()
        rule.waitForIdle(); assertEquals(expected(a, 100f), events)
    }
    private fun custom(a: Attachment, unit: DistanceUnit) {
        mount(a, unit); open(a); customEntry(a)
        rule.onNode(hasSetTextAction()).performTextReplacement("0")
        rule.onNodeWithText("Apply").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement("2001")
        rule.onNodeWithText("Apply").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement("25.5")
        rule.onNodeWithText("Apply").assertIsEnabled().performClick()
        rule.waitForIdle(); assertEquals(expected(a, 25.5f), events)
    }
    private fun customEntry(a: Attachment) {
        val index = when(a) { Attachment.TARGET_TARGET -> 7; Attachment.TARGET_ZERO, Attachment.TABLE_ZERO -> 6; else -> 13 }
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(index)
        rule.onAllNodesWithText("Custom...").onFirst().performClick()
        rule.waitForIdle()
    }
    private fun cancel(a: Attachment) {
        mount(a, DistanceUnit.METERS); open(a); customEntry(a)
        rule.onNodeWithText("Cancel").performClick()
        rule.waitForIdle(); assertTrue(events.isEmpty())
    }
    private fun dismissExplanation(a: Attachment) {
        mount(a, DistanceUnit.METERS); open(a)
        rule.onNodeWithContentDescription("Parameter Explanation").performClick()
        rule.onNodeWithContentDescription("Close sheet").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { it() }
        rule.waitForIdle(); assertTrue(events.isEmpty())
    }
    @Test fun favorites_target_meters_education() = education(Attachment.FAVORITES_TARGET, DistanceUnit.METERS)
    @Test fun favorites_target_meters_preset() = preset(Attachment.FAVORITES_TARGET, DistanceUnit.METERS)
    @Test fun favorites_target_meters_custom() = custom(Attachment.FAVORITES_TARGET, DistanceUnit.METERS)
    @Test fun favorites_target_yards_education() = education(Attachment.FAVORITES_TARGET, DistanceUnit.YARDS)
    @Test fun favorites_target_yards_preset() = preset(Attachment.FAVORITES_TARGET, DistanceUnit.YARDS)
    @Test fun favorites_target_yards_custom() = custom(Attachment.FAVORITES_TARGET, DistanceUnit.YARDS)
    @Test fun favorites_target_cancel() = cancel(Attachment.FAVORITES_TARGET)
    @Test fun favorites_target_dismissExplanation() = dismissExplanation(Attachment.FAVORITES_TARGET)
    @Test fun favorites_zero_meters_education() = education(Attachment.FAVORITES_ZERO, DistanceUnit.METERS)
    @Test fun favorites_zero_meters_preset() = preset(Attachment.FAVORITES_ZERO, DistanceUnit.METERS)
    @Test fun favorites_zero_meters_custom() = custom(Attachment.FAVORITES_ZERO, DistanceUnit.METERS)
    @Test fun favorites_zero_yards_education() = education(Attachment.FAVORITES_ZERO, DistanceUnit.YARDS)
    @Test fun favorites_zero_yards_preset() = preset(Attachment.FAVORITES_ZERO, DistanceUnit.YARDS)
    @Test fun favorites_zero_yards_custom() = custom(Attachment.FAVORITES_ZERO, DistanceUnit.YARDS)
    @Test fun favorites_zero_cancel() = cancel(Attachment.FAVORITES_ZERO)
    @Test fun favorites_zero_dismissExplanation() = dismissExplanation(Attachment.FAVORITES_ZERO)
    @Test fun target_target_meters_education() = education(Attachment.TARGET_TARGET, DistanceUnit.METERS)
    @Test fun target_target_meters_preset() = preset(Attachment.TARGET_TARGET, DistanceUnit.METERS)
    @Test fun target_target_meters_custom() = custom(Attachment.TARGET_TARGET, DistanceUnit.METERS)
    @Test fun target_target_yards_education() = education(Attachment.TARGET_TARGET, DistanceUnit.YARDS)
    @Test fun target_target_yards_preset() = preset(Attachment.TARGET_TARGET, DistanceUnit.YARDS)
    @Test fun target_target_yards_custom() = custom(Attachment.TARGET_TARGET, DistanceUnit.YARDS)
    @Test fun target_target_cancel() = cancel(Attachment.TARGET_TARGET)
    @Test fun target_target_dismissExplanation() = dismissExplanation(Attachment.TARGET_TARGET)
    @Test fun target_zero_meters_education() = education(Attachment.TARGET_ZERO, DistanceUnit.METERS)
    @Test fun target_zero_meters_preset() = preset(Attachment.TARGET_ZERO, DistanceUnit.METERS)
    @Test fun target_zero_meters_custom() = custom(Attachment.TARGET_ZERO, DistanceUnit.METERS)
    @Test fun target_zero_yards_education() = education(Attachment.TARGET_ZERO, DistanceUnit.YARDS)
    @Test fun target_zero_yards_preset() = preset(Attachment.TARGET_ZERO, DistanceUnit.YARDS)
    @Test fun target_zero_yards_custom() = custom(Attachment.TARGET_ZERO, DistanceUnit.YARDS)
    @Test fun target_zero_cancel() = cancel(Attachment.TARGET_ZERO)
    @Test fun target_zero_dismissExplanation() = dismissExplanation(Attachment.TARGET_ZERO)
    @Test fun table_add_meters_education() = education(Attachment.TABLE_ADD, DistanceUnit.METERS)
    @Test fun table_add_meters_preset() = preset(Attachment.TABLE_ADD, DistanceUnit.METERS)
    @Test fun table_add_meters_custom() = custom(Attachment.TABLE_ADD, DistanceUnit.METERS)
    @Test fun table_add_yards_education() = education(Attachment.TABLE_ADD, DistanceUnit.YARDS)
    @Test fun table_add_yards_preset() = preset(Attachment.TABLE_ADD, DistanceUnit.YARDS)
    @Test fun table_add_yards_custom() = custom(Attachment.TABLE_ADD, DistanceUnit.YARDS)
    @Test fun table_add_cancel() = cancel(Attachment.TABLE_ADD)
    @Test fun table_add_dismissExplanation() = dismissExplanation(Attachment.TABLE_ADD)
    @Test fun table_zero_meters_education() = education(Attachment.TABLE_ZERO, DistanceUnit.METERS)
    @Test fun table_zero_meters_preset() = preset(Attachment.TABLE_ZERO, DistanceUnit.METERS)
    @Test fun table_zero_meters_custom() = custom(Attachment.TABLE_ZERO, DistanceUnit.METERS)
    @Test fun table_zero_yards_education() = education(Attachment.TABLE_ZERO, DistanceUnit.YARDS)
    @Test fun table_zero_yards_preset() = preset(Attachment.TABLE_ZERO, DistanceUnit.YARDS)
    @Test fun table_zero_yards_custom() = custom(Attachment.TABLE_ZERO, DistanceUnit.YARDS)
    @Test fun table_zero_cancel() = cancel(Attachment.TABLE_ZERO)
    @Test fun table_zero_dismissExplanation() = dismissExplanation(Attachment.TABLE_ZERO)
    @Test fun actualTargetUnitControlReopensBothExplanations() {
        val calibration = mutableStateOf(TargetCalibration(distanceUnit = DistanceUnit.YARDS))
        rule.setContent { MaterialTheme {
            BallisticParametersRow(AnalysisMode.SET_AIM_POINT, calibration.value, onAction = { action ->
                events.add(action)
                if(action is TargetAnalysisUiAction.SelectDistanceUnit) calibration.value = calibration.value.copy(distanceUnit = action.unit)
            })
        } }
        val counts = mutableListOf<Int>()
        for(unit in listOf(DistanceUnit.METERS, DistanceUnit.YARDS)) {
            rule.onNode(hasText("Unit:", substring = true) and hasClickAction()).performScrollTo().performClick()
            rule.onNode(hasScrollToIndexAction()).performScrollToIndex(DistanceUnit.entries.indexOf(unit))
            rule.onNodeWithText("Select").performClick()
            rule.runOnIdle { assertEquals(unit, calibration.value.distanceUnit) }
            for(a in listOf(Attachment.TARGET_ZERO, Attachment.TARGET_TARGET)) {
                open(a); rule.onNodeWithContentDescription("Parameter Explanation").performClick()
                rule.onNodeWithText(rule.activity.getString(R.string.section_what_is_it)).assertExists()
        rule.onNodeWithText(rule.activity.getString(R.string.section_how_it_influences)).assertExists()
                counts += rule.onAllNodesWithText(rule.activity.getString(R.string.section_active_specs)).fetchSemanticsNodes().size
                rule.onNodeWithContentDescription("Close sheet").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { it() }
            }
        }
        assertEquals(listOf(TargetAnalysisUiAction.SelectDistanceUnit(DistanceUnit.METERS), TargetAnalysisUiAction.SelectDistanceUnit(DistanceUnit.YARDS)), events)
        assertEquals(listOf(0, 0, 0, 0), counts)
    }
    @Test fun actualTableLocalUnitControlReopensZeroAndAdd() {
        val params = mutableStateOf(BallisticTrajectoryParams(unitSystem = MeasurementUnitSystem.IMPERIAL))
        rule.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            BallisticTableSetupCard(params.value, { action ->
                events.add(action)
                if(action is BallisticTableUiAction.ToggleUnitSystem) params.value = params.value.copy(unitSystem = action.unitSystem)
            })
            BallisticCustomDistanceSection(BallisticTableUiState.Success(params.value,
                BallisticTrajectoryResult(params.value, emptyList(), nearZeroDistance = null, farZeroDistance = 100f,
                    apexDistance = 0f, apexHeightDeviation = 0f)), events::add)
        } } }
        val counts = mutableListOf<Int>()
        for(system in listOf(MeasurementUnitSystem.METRIC, MeasurementUnitSystem.IMPERIAL)) {
            rule.onNodeWithText(if(system == MeasurementUnitSystem.METRIC) "Metric (m, cm, m/s)" else "Imperial (yd, in, fps)").performScrollTo().performClick()
            rule.runOnIdle { assertEquals(system, params.value.unitSystem) }
            for(a in listOf(Attachment.TABLE_ZERO, Attachment.TABLE_ADD)) {
                open(a); rule.onNodeWithContentDescription("Parameter Explanation").performClick()
                rule.onNodeWithText(rule.activity.getString(R.string.section_what_is_it)).assertExists()
        rule.onNodeWithText(rule.activity.getString(R.string.section_how_it_influences)).assertExists()
                counts += rule.onAllNodesWithText(rule.activity.getString(R.string.section_active_specs)).fetchSemanticsNodes().size
                rule.onNodeWithContentDescription("Close sheet").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) { it() }
            }
        }
        assertEquals(listOf(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.METRIC), BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.IMPERIAL)), events)
        assertEquals(listOf(0, 0, 0, 0), counts)
    }
    @Test fun actualSettingsDistanceControlEmitsGranularActionInHybridSystem() {
        val unit = mutableStateOf(DistanceUnit.YARDS)
        rule.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            SettingsUnitsCard(unitSystem = MeasurementUnitSystem.IMPERIAL, scaleUnit = MeasurementUnit.INCHES,
                distanceUnit = unit.value, turretIncrement = TurretIncrement.MOA_QUARTER,
                velocityUnit = VelocityUnit.FEET_PER_SECOND, hideInlineMetricButtons = false,
                onSelectUnitSystem = {}, onSelectScaleUnit = {}, onSelectDistanceUnit = {
                    events.add(SettingsUiAction.SelectDistanceUnit(it)); unit.value = it
                }, onSelectTurretIncrement = {}, onSelectVelocityUnit = {}, onToggleHideInlineMetric = {})
        } } }
        rule.onNodeWithText("Meters (m)").performScrollTo().performClick()
        rule.runOnIdle { assertEquals(DistanceUnit.METERS, unit.value) }
        rule.onNodeWithText("Yards (yd)").performScrollTo().performClick()
        assertEquals(listOf(SettingsUiAction.SelectDistanceUnit(DistanceUnit.METERS), SettingsUiAction.SelectDistanceUnit(DistanceUnit.YARDS)), events)
    }
    private fun fractionalPresetFallback(a: Attachment, unit: DistanceUnit) {
        mount(a, unit, 25.5f); open(a)
        rule.onNodeWithText("Select").performClick()
        val value = when(a) { Attachment.TARGET_TARGET -> 10f; Attachment.TABLE_ADD -> 100f; else -> 25f }
        assertEquals(expected(a, value), events)
    }
    @Test fun favoritesTargetFractionalDraftUsesFirstPreset() = fractionalPresetFallback(Attachment.FAVORITES_TARGET, DistanceUnit.METERS)
    @Test fun favoritesZeroFractionalDraftUsesFirstPreset() = fractionalPresetFallback(Attachment.FAVORITES_ZERO, DistanceUnit.YARDS)
    @Test fun targetTargetFractionalDraftUsesFirstPreset() = fractionalPresetFallback(Attachment.TARGET_TARGET, DistanceUnit.METERS)
    @Test fun targetZeroFractionalDraftUsesFirstPreset() = fractionalPresetFallback(Attachment.TARGET_ZERO, DistanceUnit.YARDS)
    @Test fun tableZeroFractionalDraftUsesFirstPreset() = fractionalPresetFallback(Attachment.TABLE_ZERO, DistanceUnit.METERS)
    @Test fun tableAddAlwaysUsesDeclaredInitial100Preset() = fractionalPresetFallback(Attachment.TABLE_ADD, DistanceUnit.YARDS)
    private fun favoritesHybrid(unit: DistanceUnit) {
        val system = if(unit == DistanceUnit.METERS) MeasurementUnitSystem.IMPERIAL else MeasurementUnitSystem.METRIC
        rule.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) {
            SettingsUnitsCard(unitSystem = system, scaleUnit = MeasurementUnit.INCHES, distanceUnit = unit,
                turretIncrement = TurretIncrement.MOA_QUARTER, velocityUnit = VelocityUnit.FEET_PER_SECOND,
                hideInlineMetricButtons = false, onSelectUnitSystem = {}, onSelectScaleUnit = {},
                onSelectDistanceUnit = {}, onSelectTurretIncrement = {}, onSelectVelocityUnit = {}, onToggleHideInlineMetric = {})
            BallisticDistanceSection("100", { events.add("target:$it") }, unit, "100", { events.add("zero:$it") })
        } } }
        // Explicit declared distance unit remains authoritative in this hybrid component fixture.
        rule.onNode(hasContentDescription("Target Distance: 100 ${unit.symbol}")).performScrollTo().performClick()
        rule.onNodeWithText("Select").performClick()
        rule.onNode(hasContentDescription("Optic Zero Distance: 100 ${unit.symbol}")).performScrollTo().performClick()
        rule.onNodeWithText("Select").performClick()
        assertEquals(listOf("target:100", "zero:100"), events)
    }
    @Test fun favoritesExplicitMetersWithImperialOverallSystem() = favoritesHybrid(DistanceUnit.METERS)
    @Test fun favoritesExplicitYardsWithMetricOverallSystem() = favoritesHybrid(DistanceUnit.YARDS)
}
