package com.eli.ballisticspec.core.ui.components.picker

import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.TurretIncrement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParameterExplanationTest {

    @Test
    fun gunTypeReturnsStringResourceForAllPresets() {
        val getter = ParameterExplanations.GUN_TYPE.getItemSpecs
        assertNotNull(getter)

        for (preset in GunTypePreset.entries) {
            val result = getter!!(preset)
            assertNotNull("Failed for $preset", result)
            assertTrue("Expected StringResource for $preset", result is UiText.StringResource)
        }

        val ar15 = getter!!(GunTypePreset.AR15) as UiText.StringResource
        assertEquals(R.string.exp_gun_type_ar15_specs, ar15.resId)
    }

    @Test
    fun referenceScaleReturnsStringResourceWithFormat() {
        val getter = ParameterExplanations.REFERENCE_SCALE.getItemSpecs
        assertNotNull(getter)

        val result = getter!!("1.0 in") as UiText.StringResource
        assertEquals(R.string.exp_reference_scale_specs_format, result.resId)
        assertEquals(listOf("1.0 in"), result.args)
    }

    @Test
    fun riserHeightReturnsStringResourceForAllStandardHeights() {
        val getter = ParameterExplanations.RISER_HEIGHT.getItemSpecs
        assertNotNull(getter)

        val absent = getter!!(0.00f) as UiText.StringResource
        assertEquals(R.string.exp_riser_specs_absent, absent.resId)

        val cowitness = getter(RiserPreset(0.20f)) as UiText.StringResource
        assertEquals(R.string.exp_riser_specs_absolute_cowitness, cowitness.resId)

        val lowerThird = getter(0.36f) as UiText.StringResource
        assertEquals(R.string.exp_riser_specs_lower_third, lowerThird.resId)

        val unityFast = getter(0.72f) as UiText.StringResource
        assertEquals(R.string.exp_riser_specs_unity_fast, unityFast.resId)

        val hydraNvg = getter(1.05f) as UiText.StringResource
        assertEquals(R.string.exp_riser_specs_hydra_nvg, hydraNvg.resId)

        val carryHandle = getter(1.60f) as UiText.StringResource
        assertEquals(R.string.exp_riser_specs_carry_handle, carryHandle.resId)

        val custom = getter(0.49f) as UiText.StringResource
        assertEquals(R.string.exp_riser_specs_custom_format, custom.resId)
        assertEquals(listOf(0.49f), custom.args)
    }

    @Test
    fun turretIncrementReturnsStringResourceForAllPresets() {
        val getter = ParameterExplanations.TURRET_INCREMENT.getItemSpecs
        assertNotNull(getter)

        for (preset in TurretIncrement.entries) {
            val result = getter!!(preset)
            assertNotNull("Failed for $preset", result)
            assertTrue("Expected StringResource for $preset", result is UiText.StringResource)
            val res = result as UiText.StringResource
            val expectedFormat = when (preset) {
                TurretIncrement.MIL_TENTH, TurretIncrement.MIL_HALF_TENTH -> R.string.exp_turret_mil_specs_format
                else -> R.string.exp_turret_moa_specs_format
            }
            assertEquals(expectedFormat, res.resId)
            assertEquals(4, res.args.size)
            assertTrue("Localized prose belongs in the format resource", res.args.drop(1).all {
                it is String && it.toDoubleOrNull() != null
            })
        }
    }

    @Test
    fun unitSystemReturnsDedicatedStringResources() {
        val getter = ParameterExplanations.UNIT_SYSTEM.getItemSpecs
        assertNotNull(getter)

        val imperial = getter!!(MeasurementUnitSystem.IMPERIAL) as UiText.StringResource
        assertEquals(R.string.exp_unit_system_imperial_specs, imperial.resId)

        val metric = getter(MeasurementUnitSystem.METRIC) as UiText.StringResource
        assertEquals(R.string.exp_unit_system_metric_specs, metric.resId)
    }

    @Test
    fun ammoPresetReturnsStringResourceWithFormatForAllPresets() {
        val getter = ParameterExplanations.AMMO_PRESET.getItemSpecs
        assertNotNull(getter)

        for (preset in AmmoTrajectoryPreset.entries) {
            val result = getter!!(preset)
            assertNotNull("Failed for $preset", result)
            assertTrue("Expected StringResource for $preset", result is UiText.StringResource)
            val res = result as UiText.StringResource
            assertEquals(R.string.exp_ammo_preset_specs_format, res.resId)
            assertEquals(5, res.args.size)
        }
    }
}
