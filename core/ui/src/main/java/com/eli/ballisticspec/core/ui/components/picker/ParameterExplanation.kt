package com.eli.ballisticspec.core.ui.components.picker

import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.TurretIncrement
import kotlin.math.abs

data class ParameterExplanation(
    val title: UiText,
    val whatIsIt: UiText,
    val influence: UiText,
    val recommendations: UiText? = null,
    val getItemSpecs: ((Any?) -> UiText?)? = null
)

object ParameterExplanations {

    val GUN_TYPE = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_gun_type_title),
        whatIsIt = UiText.StringResource(R.string.exp_gun_type_what),
        influence = UiText.StringResource(R.string.exp_gun_type_influence),
        recommendations = UiText.StringResource(R.string.exp_gun_type_tips),
        getItemSpecs = { item ->
            val preset = when (item) {
                is GunTypePreset -> item
                is String -> GunTypePreset.entries.firstOrNull { it.name.equals(item, ignoreCase = true) }
                else -> null
            }
            when (preset) {
                GunTypePreset.AR15 -> UiText.StringResource(R.string.exp_gun_type_ar15_specs)
                GunTypePreset.AR10 -> UiText.StringResource(R.string.exp_gun_type_ar10_specs)
                GunTypePreset.BOLT_ACTION -> UiText.StringResource(R.string.exp_gun_type_bolt_action_specs)
                GunTypePreset.AK47 -> UiText.StringResource(R.string.exp_gun_type_custom_specs)
                GunTypePreset.HANDGUN -> UiText.StringResource(R.string.exp_gun_type_service_handgun_specs)
                GunTypePreset.HANDGUN_RMR -> UiText.StringResource(R.string.exp_gun_type_concealed_handgun_specs)
                GunTypePreset.PCC -> UiText.StringResource(R.string.exp_gun_type_pcc_specs)
                GunTypePreset.RIMFIRE -> UiText.StringResource(R.string.exp_gun_type_rimfire_specs)
                GunTypePreset.SHOTGUN_SLUG -> UiText.StringResource(R.string.exp_gun_type_hunting_rifle_specs)
                null -> if (item != null) UiText.StringResource(R.string.exp_gun_type_custom_specs) else null
            }
        }
    )

    val REFERENCE_SCALE = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_scale_title),
        whatIsIt = UiText.StringResource(R.string.exp_scale_what),
        influence = UiText.StringResource(R.string.exp_scale_influence),
        recommendations = UiText.StringResource(R.string.exp_scale_tips),
        getItemSpecs = { item ->
            if (item != null) {
                UiText.StringResource(
                    R.string.exp_reference_scale_specs_format,
                    args = listOf(item.toString())
                )
            } else null
        }
    )

    val RISER_HEIGHT = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_riser_title),
        whatIsIt = UiText.StringResource(R.string.exp_riser_what),
        influence = UiText.StringResource(R.string.exp_riser_influence),
        recommendations = UiText.StringResource(R.string.exp_riser_tips),
        getItemSpecs = { item ->
            val height = when (item) {
                is RiserPreset -> item.heightInches
                is Float -> item
                is Number -> item.toFloat()
                else -> null
            } ?: return@ParameterExplanation null

            when {
                abs(height - 0.00f) < 0.001f -> UiText.StringResource(R.string.exp_riser_specs_absent)
                abs(height - 0.20f) < 0.001f -> UiText.StringResource(R.string.exp_riser_specs_absolute_cowitness)
                abs(height - 0.36f) < 0.001f -> UiText.StringResource(R.string.exp_riser_specs_lower_third)
                abs(height - 0.72f) < 0.001f -> UiText.StringResource(R.string.exp_riser_specs_unity_fast)
                abs(height - 1.05f) < 0.001f -> UiText.StringResource(R.string.exp_riser_specs_hydra_nvg)
                height >= 1.50f -> UiText.StringResource(R.string.exp_riser_specs_carry_handle)
                else -> UiText.StringResource(
                    R.string.exp_riser_specs_custom_format,
                    args = listOf(height)
                )
            }
        }
    )

    val CALIBER = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_caliber_title),
        whatIsIt = UiText.StringResource(R.string.exp_caliber_what),
        influence = UiText.StringResource(R.string.exp_caliber_influence),
        recommendations = UiText.StringResource(R.string.exp_caliber_tips),
        getItemSpecs = { item ->
            when (item) {
                CaliberPreset.CAL_9MM -> UiText.StringResource(
                    R.string.exp_caliber_preset_specs,
                    args = listOf("9mm Luger", CaliberPreset.CAL_9MM.diameterInches,
                        CaliberPreset.CAL_9MM.diameterInches * 25.4)
                )
                CaliberPreset.CAL_223_REM -> UiText.StringResource(
                    R.string.exp_caliber_preset_specs,
                    args = listOf(".223 Rem / 5.56mm NATO", CaliberPreset.CAL_223_REM.diameterInches,
                        CaliberPreset.CAL_223_REM.diameterInches * 25.4)
                )
                CaliberPreset.CAL_308_WIN -> UiText.StringResource(
                    R.string.exp_caliber_preset_specs,
                    args = listOf(".308 Win / 7.62mm NATO", CaliberPreset.CAL_308_WIN.diameterInches,
                        CaliberPreset.CAL_308_WIN.diameterInches * 25.4)
                )
                CaliberPreset.CAL_65_CREEDMOOR -> UiText.StringResource(
                    R.string.exp_caliber_preset_specs,
                    args = listOf("6.5mm Creedmoor", CaliberPreset.CAL_65_CREEDMOOR.diameterInches,
                        CaliberPreset.CAL_65_CREEDMOOR.diameterInches * 25.4)
                )
                CaliberPreset.CAL_22LR -> UiText.StringResource(
                    R.string.exp_caliber_preset_specs,
                    args = listOf(".22 LR", CaliberPreset.CAL_22LR.diameterInches,
                        CaliberPreset.CAL_22LR.diameterInches * 25.4)
                )
                CaliberPreset.CAL_762_39 -> UiText.StringResource(
                    R.string.exp_caliber_preset_specs,
                    args = listOf("7.62x39mm", CaliberPreset.CAL_762_39.diameterInches,
                        CaliberPreset.CAL_762_39.diameterInches * 25.4)
                )
                CaliberPreset.CAL_300_BLK -> UiText.StringResource(
                    R.string.exp_caliber_preset_specs,
                    args = listOf(".300 AAC Blackout", CaliberPreset.CAL_300_BLK.diameterInches,
                        CaliberPreset.CAL_300_BLK.diameterInches * 25.4)
                )
                CaliberPreset.CAL_12GA_SLUG -> UiText.StringResource(
                    R.string.exp_caliber_preset_specs,
                    args = listOf("12 Gauge Slug", CaliberPreset.CAL_12GA_SLUG.diameterInches,
                        CaliberPreset.CAL_12GA_SLUG.diameterInches * 25.4)
                )
                else -> null
            }
        }
    )

    val TURRET_INCREMENT = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_turret_title),
        whatIsIt = UiText.StringResource(R.string.exp_turret_what),
        influence = UiText.StringResource(R.string.exp_turret_influence),
        recommendations = UiText.StringResource(R.string.exp_turret_tips),
        getItemSpecs = { item ->
            when (item) {
                TurretIncrement.MIL_TENTH -> UiText.StringResource(
                    R.string.exp_turret_specs_format,
                    args = listOf(
                        "0.1 MIL (MRAD)",
                        "1 click = 0.1 mrad",
                        "1.0 cm at 100 m (0.36 in at 100 yd)."
                    )
                )
                TurretIncrement.MOA_QUARTER -> UiText.StringResource(
                    R.string.exp_turret_specs_format,
                    args = listOf(
                        "1/4 MOA",
                        "1 click = 0.25 MOA",
                        "0.26 in at 100 yd (0.73 cm at 100 m)."
                    )
                )
                TurretIncrement.MOA_HALF -> UiText.StringResource(
                    R.string.exp_turret_specs_format,
                    args = listOf(
                        "1/2 MOA",
                        "1 click = 0.50 MOA",
                        "0.52 in at 100 yd (1.45 cm at 100 m)."
                    )
                )
                TurretIncrement.MOA_EIGHTH -> UiText.StringResource(
                    R.string.exp_turret_specs_format,
                    args = listOf(
                        "1/8 MOA",
                        "1 click = 0.125 MOA",
                        "0.13 in at 100 yd (0.36 cm at 100 m)."
                    )
                )
                TurretIncrement.MIL_HALF_TENTH -> UiText.StringResource(
                    R.string.exp_turret_specs_format,
                    args = listOf(
                        "0.05 MIL",
                        "1 click = 0.05 mrad",
                        "0.5 cm at 100 m (0.18 in at 100 yd)."
                    )
                )
                else -> null
            }
        }
    )

    val TARGET_DISTANCE = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_target_dist_title),
        whatIsIt = UiText.StringResource(R.string.exp_target_dist_what),
        influence = UiText.StringResource(R.string.exp_target_dist_influence),
        recommendations = UiText.StringResource(R.string.exp_target_dist_tips)
    )

    val ZERO_DISTANCE = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_zero_dist_title),
        whatIsIt = UiText.StringResource(R.string.exp_zero_dist_what),
        influence = UiText.StringResource(R.string.exp_zero_dist_influence),
        recommendations = UiText.StringResource(R.string.exp_zero_dist_tips)
    )

    val UNIT_SYSTEM = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_unit_sys_title),
        whatIsIt = UiText.StringResource(R.string.exp_unit_sys_what),
        influence = UiText.StringResource(R.string.exp_unit_sys_influence),
        recommendations = UiText.StringResource(R.string.exp_unit_sys_tips),
        getItemSpecs = { item ->
            when (item) {
                MeasurementUnitSystem.IMPERIAL -> UiText.StringResource(R.string.exp_unit_system_imperial_specs)
                MeasurementUnitSystem.METRIC -> UiText.StringResource(R.string.exp_unit_system_metric_specs)
                else -> null
            }
        }
    )

    val AMMO_PRESET = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_ammo_title),
        whatIsIt = UiText.StringResource(R.string.exp_ammo_what),
        influence = UiText.StringResource(R.string.exp_ammo_influence),
        recommendations = UiText.StringResource(R.string.exp_ammo_tips),
        getItemSpecs = { item ->
            when (item) {
                AmmoTrajectoryPreset.NATO_556_M193 -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf("5.56 NATO (55gr M193)", 975, 3200, 0.243f, 2.60f)
                )
                AmmoTrajectoryPreset.NATO_556_M855 -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf("5.56 NATO (62gr M855)", 930, 3050, 0.304f, 2.60f)
                )
                AmmoTrajectoryPreset.WIN_308_M118LR -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf(".308 Win (175gr M118LR)", 790, 2590, 0.496f, 1.50f)
                )
                AmmoTrajectoryPreset.AK_762_39 -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf("7.62x39mm (123gr FMJ)", 710, 2330, 0.294f, 1.90f)
                )
                AmmoTrajectoryPreset.BLK_300_SUPER -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf(".300 BLK Supersonic (125gr)", 675, 2215, 0.320f, 2.60f)
                )
                AmmoTrajectoryPreset.BLK_300_SUB -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf(".300 BLK Subsonic (220gr)", 315, 1030, 0.450f, 2.60f)
                )
                AmmoTrajectoryPreset.CREEDMOOR_65 -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf("6.5 Creedmoor (140gr ELD-M)", 825, 2700, 0.625f, 1.50f)
                )
                AmmoTrajectoryPreset.LUGER_9MM -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf("9mm Luger (115gr FMJ)", 360, 1180, 0.145f, 1.10f)
                )
                AmmoTrajectoryPreset.RIMFIRE_22LR -> UiText.StringResource(
                    R.string.exp_ammo_preset_specs_format,
                    args = listOf(".22 LR (40gr LRN)", 330, 1080, 0.125f, 1.50f)
                )
                else -> null
            }
        }
    )
}
