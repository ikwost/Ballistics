package com.eli.testai.core.ui.components.picker

import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.util.UiText
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.domain.model.TurretIncrement
import kotlin.math.roundToInt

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
                GunTypePreset.AR15 -> UiText.DynamicString("Active Pick: AR-15 / M4 / M16\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: .223 Rem / 5.56mm NATO\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 2.60\" (Receiver to Optic Center)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 50 yd / 200 yd")
                GunTypePreset.AR10 -> UiText.DynamicString("Active Pick: AR-10 / SR-25 (.308 Platform)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: .308 Win / 7.62mm NATO\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 2.65\" (Receiver to Optic Center)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 100 yd")
                GunTypePreset.BOLT_ACTION -> UiText.DynamicString("Active Pick: Bolt-Action Rifle\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: .308 Win / 6.5 Creedmoor\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 1.50\" (Baseline Scope Ring Level)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 100 yd")
                GunTypePreset.AK47 -> UiText.DynamicString("Active Pick: AK-47 / AK-74\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: 7.62x39mm\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 1.90\" (Bore to Iron Sight Level)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 100 yd")
                GunTypePreset.HANDGUN -> UiText.DynamicString("Active Pick: Handgun / Pistol (Iron Sights)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: 9mm Luger\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 0.80\" (Bore to Top Sight)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 25 yd")
                GunTypePreset.HANDGUN_RMR -> UiText.DynamicString("Active Pick: Handgun w/ Red Dot (RDS)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: 9mm Luger\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 1.10\" (Bore to RDS Window)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 25 yd")
                GunTypePreset.PCC -> UiText.DynamicString("Active Pick: Pistol Caliber Carbine (PCC)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: 9mm Luger\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 2.60\" (Carbine Optic Level)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 25 yd / 50 yd")
                GunTypePreset.RIMFIRE -> UiText.DynamicString("Active Pick: Rimfire .22 LR\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: .22 LR\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 1.50\" (Scope Ring Level)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 50 yd")
                GunTypePreset.SHOTGUN_SLUG -> UiText.DynamicString("Active Pick: Shotgun (Slug)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Default Caliber: 12 Gauge Slug\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: 1.40\" (Sight Line Level)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Typical Zero Distance: 50 yd")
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
                UiText.DynamicString("Active Pick: Reference Length of $item\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Scaling: All impact offsets, group sizes, and mean radius will be calculated relative to this exact $item distance.")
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
                0.00f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0f } -> UiText.DynamicString("Active Pick: Riser Absent (0.0\")\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: Standard baseline (~1.5\" - 2.6\" above bore center line).")
                0.20f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.20f } -> UiText.DynamicString("Active Pick: Absolute Cowitness (+0.20\")\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: +0.20\" above receiver baseline. Iron sights align in center of optic.")
                0.36f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.36f } -> UiText.DynamicString("Active Pick: Lower 1/3 Cowitness (+0.36\")\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: +0.36\" above receiver baseline. Most popular standard AR-15 mount.")
                0.49f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.49f } -> UiText.DynamicString("Active Pick: Badger C1 1.70\" (+0.49\")\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: +0.49\" above receiver baseline. Enhanced ergonomic chin-weld.")
                0.72f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.72f } -> UiText.DynamicString("Active Pick: 1.93\" Tall Mount (+0.72\")\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: +0.72\" above receiver baseline. Heads-up posture mount.")
                1.05f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 1.05f } -> UiText.DynamicString("Active Pick: 2.26\" Unity FAST (+1.05\")\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: +1.05\" above receiver baseline. Optimized for night vision and gas masks.")
                is Float -> UiText.DynamicString("Active Pick: Custom Riser +${item}\"\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height: Receiver baseline + ${item} inches above bore line.")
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
                CaliberPreset.CAL_9MM -> UiText.DynamicString("Active Pick: 9mm Luger\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Bullet Diameter: 0.355 in (9.02 mm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Visual Overlay: Shot impact circles drawn at exact 9mm scale.")
                CaliberPreset.CAL_223_REM -> UiText.DynamicString("Active Pick: .223 Rem / 5.56mm NATO\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Bullet Diameter: 0.224 in (5.70 mm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Visual Overlay: Shot impact circles drawn at exact 5.56mm scale.")
                CaliberPreset.CAL_308_WIN -> UiText.DynamicString("Active Pick: .308 Win / 7.62mm NATO\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Bullet Diameter: 0.308 in (7.82 mm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Visual Overlay: Shot impact circles drawn at exact 7.62mm scale.")
                CaliberPreset.CAL_65_CREEDMOOR -> UiText.DynamicString("Active Pick: 6.5mm Creedmoor\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Bullet Diameter: 0.264 in (6.71 mm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Visual Overlay: Shot impact circles drawn at exact 6.5mm scale.")
                CaliberPreset.CAL_22LR -> UiText.DynamicString("Active Pick: .22 LR\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Bullet Diameter: 0.223 in (5.68 mm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Visual Overlay: Shot impact circles drawn at exact .22 LR scale.")
                CaliberPreset.CAL_762_39 -> UiText.DynamicString("Active Pick: 7.62x39mm\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Bullet Diameter: 0.311 in (7.90 mm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Visual Overlay: Shot impact circles drawn at exact 7.62x39 scale.")
                CaliberPreset.CAL_300_BLK -> UiText.DynamicString("Active Pick: .300 AAC Blackout\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Bullet Diameter: 0.308 in (7.82 mm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Visual Overlay: Shot impact circles drawn at exact .300 BLK scale.")
                CaliberPreset.CAL_12GA_SLUG -> UiText.DynamicString("Active Pick: 12 Gauge Slug\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Bullet Diameter: 0.729 in (18.5 mm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Visual Overlay: Shot impact circles drawn at exact 12 gauge slug scale.")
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
                TurretIncrement.MIL_TENTH -> UiText.DynamicString("Active Pick: 0.1 MIL (MRAD)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Click Value: 1 click = 0.1 mrad\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Impact Shift: 1.0 cm at 100 m (0.36 in at 100 yd).")
                TurretIncrement.MOA_QUARTER -> UiText.DynamicString("Active Pick: 1/4 MOA\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Click Value: 1 click = 0.25 MOA\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Impact Shift: 0.26 in at 100 yd (0.73 cm at 100 m).")
                TurretIncrement.MOA_HALF -> UiText.DynamicString("Active Pick: 1/2 MOA\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Click Value: 1 click = 0.50 MOA\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Impact Shift: 0.52 in at 100 yd (1.45 cm at 100 m).")
                TurretIncrement.MOA_EIGHTH -> UiText.DynamicString("Active Pick: 1/8 MOA\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Click Value: 1 click = 0.125 MOA\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Impact Shift: 0.13 in at 100 yd (0.36 cm at 100 m).")
                TurretIncrement.MIL_HALF_TENTH -> UiText.DynamicString("Active Pick: 0.05 MIL\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Click Value: 1 click = 0.05 mrad\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Impact Shift: 0.5 cm at 100 m (0.18 in at 100 yd).")
                else -> null
            }
        }
    )

    val TARGET_DISTANCE = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_target_dist_title),
        whatIsIt = UiText.StringResource(R.string.exp_target_dist_what),
        influence = UiText.StringResource(R.string.exp_target_dist_influence),
        recommendations = UiText.StringResource(R.string.exp_target_dist_tips),
        getItemSpecs = { item ->
            val dist = when (item) {
                is Float -> item.roundToInt()
                is Number -> item.toInt()
                else -> null
            }
            if (dist != null) {
                val moaInches = "%.2f".format(dist * 0.01047f)
                val mradCm = "%.1f".format(dist * 0.1f)
                UiText.DynamicString("Active Pick: Target Range @ $dist units\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ 1 MOA Group Size: $moaInches in\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ 1 MRAD Group Size: $mradCm cm")
            } else null
        }
    )

    val ZERO_DISTANCE = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_zero_dist_title),
        whatIsIt = UiText.StringResource(R.string.exp_zero_dist_what),
        influence = UiText.StringResource(R.string.exp_zero_dist_influence),
        recommendations = UiText.StringResource(R.string.exp_zero_dist_tips),
        getItemSpecs = { item ->
            val dist = when (item) {
                is Float -> item.toInt()
                is Number -> item.toInt()
                else -> null
            }
            when (dist) {
                25 -> UiText.DynamicString("Active Pick: 25 yd Zero\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Trajectory: Close-range zero. Bullet trajectory rises significantly (~5-6 in high) at 100-150 yd.")
                50 -> UiText.DynamicString("Active Pick: 50 yd Zero\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Trajectory: Modern AR-15 combat zero. Bullet crosses sight line at 50 yd and re-intersects at ~200 yd (ÃƒÆ’Ã¢â‚¬Å¡Ãƒâ€šÃ‚Â±2 in trajectory window).")
                100 -> UiText.DynamicString("Active Pick: 100 yd Zero\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Trajectory: Precision scope zero. Bullet reaches apex near 100 yd (all long-range corrections are UP holds).")
                200 -> UiText.DynamicString("Active Pick: 200 yd Zero\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Trajectory: Flat hunting zero. Maximum point-blank range for medium caliber rifles.")
                300 -> UiText.DynamicString("Active Pick: 300 yd Zero\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Trajectory: Long-range zero. Bullet trajectory arcs ~6-8 in high at mid-range 150 yd.")
                else -> if (dist != null) UiText.DynamicString("Active Pick: Zero Distance @ $dist units\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Trajectory zero reference baseline set to $dist units.") else null
            }
        }
    )

    val UNIT_SYSTEM = ParameterExplanation(
        title = UiText.StringResource(R.string.exp_unit_sys_title),
        whatIsIt = UiText.StringResource(R.string.exp_unit_sys_what),
        influence = UiText.StringResource(R.string.exp_unit_sys_influence),
        recommendations = UiText.StringResource(R.string.exp_unit_sys_tips),
        getItemSpecs = { item ->
            when (item) {
                TrajectoryUnitSystem.IMPERIAL -> UiText.DynamicString("Active Pick: Imperial System\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Range Unit: Yards (yd)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Measurement Unit: Inches (in)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Angular Unit: Minutes of Angle (MOA)")
                TrajectoryUnitSystem.METRIC -> UiText.DynamicString("Active Pick: Metric System\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Range Unit: Meters (m)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Measurement Unit: Centimeters (cm)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Angular Unit: Milliradian (MRAD)")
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
                AmmoTrajectoryPreset.NATO_556_M193 -> UiText.DynamicString("Active Pick: 5.56 NATO (55gr M193)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 975 m/s (3,200 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.243\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 2.60\"")
                AmmoTrajectoryPreset.NATO_556_M855 -> UiText.DynamicString("Active Pick: 5.56 NATO (62gr M855)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 930 m/s (3,050 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.304\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 2.60\"")
                AmmoTrajectoryPreset.WIN_308_M118LR -> UiText.DynamicString("Active Pick: .308 Win (175gr M118LR)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 790 m/s (2,590 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.496\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 1.50\"")
                AmmoTrajectoryPreset.AK_762_39 -> UiText.DynamicString("Active Pick: 7.62x39mm (123gr FMJ)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 710 m/s (2,330 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.294\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 1.90\"")
                AmmoTrajectoryPreset.BLK_300_SUPER -> UiText.DynamicString("Active Pick: .300 BLK Supersonic (125gr)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 675 m/s (2,215 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.320\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 2.60\"")
                AmmoTrajectoryPreset.BLK_300_SUB -> UiText.DynamicString("Active Pick: .300 BLK Subsonic (220gr)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 315 m/s (1,030 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.450\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 2.60\"")
                AmmoTrajectoryPreset.CREEDMOOR_65 -> UiText.DynamicString("Active Pick: 6.5 Creedmoor (140gr ELD-M)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 825 m/s (2,700 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.625\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 1.50\"")
                AmmoTrajectoryPreset.LUGER_9MM -> UiText.DynamicString("Active Pick: 9mm Luger (115gr FMJ)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 360 m/s (1,180 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.145\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 1.10\"")
                AmmoTrajectoryPreset.RIMFIRE_22LR -> UiText.DynamicString("Active Pick: .22 LR (40gr LRN)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Muzzle Velocity: 330 m/s (1,080 fps)\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Ballistic Coefficient G1: 0.125\nÃƒÆ’Ã‚Â¢ÃƒÂ¢Ã¢â‚¬Å¡Ã‚Â¬Ãƒâ€šÃ‚Â¢ Sight Height Baseline: 1.50\"")
                else -> null
            }
        }
    )
}

