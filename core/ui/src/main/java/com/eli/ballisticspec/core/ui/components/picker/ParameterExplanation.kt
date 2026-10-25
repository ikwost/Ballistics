package com.eli.ballisticspec.core.ui.components.picker

import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.TurretIncrement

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
            when (item) {
                GunTypePreset.AR15 -> UiText.DynamicString("Active Pick: AR-15 / M4 / M16\n• Default Caliber: .223 Rem / 5.56mm NATO\n• Sight Height: 2.60\" (Receiver to Optic Center)\n• Typical Zero Distance: 50 yd / 200 yd")
                GunTypePreset.AR10 -> UiText.DynamicString("Active Pick: AR-10 / SR-25 (.308 Platform)\n• Default Caliber: .308 Win / 7.62mm NATO\n• Sight Height: 2.65\" (Receiver to Optic Center)\n• Typical Zero Distance: 100 yd")
                GunTypePreset.BOLT_ACTION -> UiText.DynamicString("Active Pick: Bolt-Action Rifle\n• Default Caliber: .308 Win / 6.5 Creedmoor\n• Sight Height: 1.50\" (Baseline Scope Ring Level)\n• Typical Zero Distance: 100 yd")
                GunTypePreset.AK47 -> UiText.DynamicString("Active Pick: AK-47 / AK-74\n• Default Caliber: 7.62x39mm\n• Sight Height: 1.90\" (Bore to Iron Sight Level)\n• Typical Zero Distance: 100 yd")
                GunTypePreset.HANDGUN -> UiText.DynamicString("Active Pick: Handgun / Pistol (Iron Sights)\n• Default Caliber: 9mm Luger\n• Sight Height: 0.80\" (Bore to Top Sight)\n• Typical Zero Distance: 25 yd")
                GunTypePreset.HANDGUN_RMR -> UiText.DynamicString("Active Pick: Handgun w/ Red Dot (RDS)\n• Default Caliber: 9mm Luger\n• Sight Height: 1.10\" (Bore to RDS Window)\n• Typical Zero Distance: 25 yd")
                GunTypePreset.PCC -> UiText.DynamicString("Active Pick: Pistol Caliber Carbine (PCC)\n• Default Caliber: 9mm Luger\n• Sight Height: 2.60\" (Carbine Optic Level)\n• Typical Zero Distance: 25 yd / 50 yd")
                GunTypePreset.RIMFIRE -> UiText.DynamicString("Active Pick: Rimfire .22 LR\n• Default Caliber: .22 LR\n• Sight Height: 1.50\" (Scope Ring Level)\n• Typical Zero Distance: 50 yd")
                GunTypePreset.SHOTGUN_SLUG -> UiText.DynamicString("Active Pick: Shotgun (Slug)\n• Default Caliber: 12 Gauge Slug\n• Sight Height: 1.40\" (Sight Line Level)\n• Typical Zero Distance: 50 yd")
                else -> null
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
                UiText.DynamicString("Active Pick: Reference Length of $item\n• Scaling: All impact offsets, group sizes, and mean radius will be calculated relative to this exact $item distance.")
            } else null
        }
    )

    val RISER_HEIGHT = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_riser_title),
        whatIsIt = UiText.StringResource(R.string.exp_riser_what),
        influence = UiText.StringResource(R.string.exp_riser_influence),
        recommendations = UiText.StringResource(R.string.exp_riser_tips),
        getItemSpecs = { item ->
            when (item) {
                0.00f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0f } -> UiText.DynamicString("Active Pick: Riser Absent (0.0\")\n• Sight Height: Standard baseline (~1.5\" - 2.6\" above bore center line).")
                0.20f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.20f } -> UiText.DynamicString("Active Pick: Absolute Cowitness (+0.20\")\n• Sight Height: +0.20\" above receiver baseline. Iron sights align in center of optic.")
                0.36f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.36f } -> UiText.DynamicString("Active Pick: Lower 1/3 Cowitness (+0.36\")\n• Sight Height: +0.36\" above receiver baseline. Most popular standard AR-15 mount.")
                0.49f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.49f } -> UiText.DynamicString("Active Pick: Badger C1 1.70\" (+0.49\")\n• Sight Height: +0.49\" above receiver baseline. Enhanced ergonomic chin-weld.")
                0.72f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.72f } -> UiText.DynamicString("Active Pick: 1.93\" Tall Mount (+0.72\")\n• Sight Height: +0.72\" above receiver baseline. Heads-up posture mount.")
                1.05f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 1.05f } -> UiText.DynamicString("Active Pick: 2.26\" Unity FAST (+1.05\")\n• Sight Height: +1.05\" above receiver baseline. Optimized for night vision and gas masks.")
                is Float -> UiText.DynamicString("Active Pick: Custom Riser +${item}\"\n• Sight Height: Receiver baseline + ${item} inches above bore line.")
                else -> null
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
                TurretIncrement.MIL_TENTH -> UiText.DynamicString("Active Pick: 0.1 MIL (MRAD)\n• Click Value: 1 click = 0.1 mrad\n• Impact Shift: 1.0 cm at 100 m (0.36 in at 100 yd).")
                TurretIncrement.MOA_QUARTER -> UiText.DynamicString("Active Pick: 1/4 MOA\n• Click Value: 1 click = 0.25 MOA\n• Impact Shift: 0.26 in at 100 yd (0.73 cm at 100 m).")
                TurretIncrement.MOA_HALF -> UiText.DynamicString("Active Pick: 1/2 MOA\n• Click Value: 1 click = 0.50 MOA\n• Impact Shift: 0.52 in at 100 yd (1.45 cm at 100 m).")
                TurretIncrement.MOA_EIGHTH -> UiText.DynamicString("Active Pick: 1/8 MOA\n• Click Value: 1 click = 0.125 MOA\n• Impact Shift: 0.13 in at 100 yd (0.36 cm at 100 m).")
                TurretIncrement.MIL_HALF_TENTH -> UiText.DynamicString("Active Pick: 0.05 MIL\n• Click Value: 1 click = 0.05 mrad\n• Impact Shift: 0.5 cm at 100 m (0.18 in at 100 yd).")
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
                MeasurementUnitSystem.IMPERIAL -> UiText.DynamicString("Active Pick: Imperial System\n• Range Unit: Yards (yd)\n• Measurement Unit: Inches (in)\n• Angular Unit: Minutes of Angle (MOA)")
                MeasurementUnitSystem.METRIC -> UiText.DynamicString("Active Pick: Metric System\n• Range Unit: Meters (m)\n• Measurement Unit: Centimeters (cm)\n• Angular Unit: Milliradian (MRAD)")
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
                AmmoTrajectoryPreset.NATO_556_M193 -> UiText.DynamicString("Active Pick: 5.56 NATO (55gr M193)\n• Muzzle Velocity: 975 m/s (3,200 fps)\n• Ballistic Coefficient G1: 0.243\n• Sight Height Baseline: 2.60\"")
                AmmoTrajectoryPreset.NATO_556_M855 -> UiText.DynamicString("Active Pick: 5.56 NATO (62gr M855)\n• Muzzle Velocity: 930 m/s (3,050 fps)\n• Ballistic Coefficient G1: 0.304\n• Sight Height Baseline: 2.60\"")
                AmmoTrajectoryPreset.WIN_308_M118LR -> UiText.DynamicString("Active Pick: .308 Win (175gr M118LR)\n• Muzzle Velocity: 790 m/s (2,590 fps)\n• Ballistic Coefficient G1: 0.496\n• Sight Height Baseline: 1.50\"")
                AmmoTrajectoryPreset.AK_762_39 -> UiText.DynamicString("Active Pick: 7.62x39mm (123gr FMJ)\n• Muzzle Velocity: 710 m/s (2,330 fps)\n• Ballistic Coefficient G1: 0.294\n• Sight Height Baseline: 1.90\"")
                AmmoTrajectoryPreset.BLK_300_SUPER -> UiText.DynamicString("Active Pick: .300 BLK Supersonic (125gr)\n• Muzzle Velocity: 675 m/s (2,215 fps)\n• Ballistic Coefficient G1: 0.320\n• Sight Height Baseline: 2.60\"")
                AmmoTrajectoryPreset.BLK_300_SUB -> UiText.DynamicString("Active Pick: .300 BLK Subsonic (220gr)\n• Muzzle Velocity: 315 m/s (1,030 fps)\n• Ballistic Coefficient G1: 0.450\n• Sight Height Baseline: 2.60\"")
                AmmoTrajectoryPreset.CREEDMOOR_65 -> UiText.DynamicString("Active Pick: 6.5 Creedmoor (140gr ELD-M)\n• Muzzle Velocity: 825 m/s (2,700 fps)\n• Ballistic Coefficient G1: 0.625\n• Sight Height Baseline: 1.50\"")
                AmmoTrajectoryPreset.LUGER_9MM -> UiText.DynamicString("Active Pick: 9mm Luger (115gr FMJ)\n• Muzzle Velocity: 360 m/s (1,180 fps)\n• Ballistic Coefficient G1: 0.145\n• Sight Height Baseline: 1.10\"")
                AmmoTrajectoryPreset.RIMFIRE_22LR -> UiText.DynamicString("Active Pick: .22 LR (40gr LRN)\n• Muzzle Velocity: 330 m/s (1,080 fps)\n• Ballistic Coefficient G1: 0.125\n• Sight Height Baseline: 1.50\"")
                else -> null
            }
        }
    )
}

