package com.eli.testai.ui.components.picker

import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.domain.model.TurretIncrement
import kotlin.math.roundToInt

data class ParameterExplanation(
    val title: String,
    val whatIsIt: String,
    val influence: String,
    val recommendations: String? = null,
    val getItemSpecs: ((Any?) -> String?)? = null
)

object ParameterExplanations {

    val GUN_TYPE = ParameterExplanation(
        title = "Gun Type",
        whatIsIt = "The classification of firearm being used for shooting target analysis (e.g. AR-15 Carbine, Handgun, Precision Bolt-Action, or Shotgun).",
        influence = "Sets default caliber profiles, expected group dispersion metrics, and target reference scale defaults tailored to firearm geometry.",
        recommendations = "Select AR-15 / Carbine for modern sporting rifles or Handgun for pistol target grouping.",
        getItemSpecs = { item ->
            when (item) {
                GunTypePreset.AR15 -> "Active Pick: AR-15 / M4 / M16\n• Default Caliber: .223 Rem / 5.56mm NATO\n• Sight Height: 2.60\" (Receiver to Optic Center)\n• Typical Zero Distance: 50 yd / 200 yd"
                GunTypePreset.AR10 -> "Active Pick: AR-10 / SR-25 (.308 Platform)\n• Default Caliber: .308 Win / 7.62mm NATO\n• Sight Height: 2.65\" (Receiver to Optic Center)\n• Typical Zero Distance: 100 yards"
                GunTypePreset.BOLT_ACTION -> "Active Pick: Bolt Action Rifle\n• Default Caliber: .308 Win / 6.5 Creedmoor\n• Sight Height: 1.50\" (Baseline Scope Ring Level)\n• Typical Zero Distance: 100 yards"
                GunTypePreset.AK47 -> "Active Pick: AK-47 / AK-74\n• Default Caliber: 7.62x39mm\n• Sight Height: 1.90\" (Bore to Iron Sight Level)\n• Typical Zero Distance: 100 yards"
                GunTypePreset.HANDGUN -> "Active Pick: Handgun / Pistol (Iron Sights)\n• Default Caliber: 9mm Luger\n• Sight Height: 0.80\" (Bore to Top Sight)\n• Typical Zero Distance: 25 yards"
                GunTypePreset.HANDGUN_RMR -> "Active Pick: Handgun w/ Red Dot (RMR)\n• Default Caliber: 9mm Luger\n• Sight Height: 1.10\" (Bore to RMR Window)\n• Typical Zero Distance: 25 yards"
                GunTypePreset.PCC -> "Active Pick: PCC / Carbine 9mm\n• Default Caliber: 9mm Luger\n• Sight Height: 2.60\" (Carbine Optic Level)\n• Typical Zero Distance: 25 yd / 50 yd"
                GunTypePreset.RIMFIRE -> "Active Pick: Rimfire .22 LR\n• Default Caliber: .22 LR\n• Sight Height: 1.50\" (Scope Ring Level)\n• Typical Zero Distance: 50 yards"
                GunTypePreset.SHOTGUN_SLUG -> "Active Pick: Shotgun (Slug)\n• Default Caliber: 12 Gauge Slug\n• Sight Height: 1.40\" (Sight Line Level)\n• Typical Zero Distance: 50 yards"
                else -> null
            }
        }
    )

    val REFERENCE_SCALE = ParameterExplanation(
        title = "Reference Scale",
        whatIsIt = "A known physical length on your target paper (e.g. a 1.0 inch grid square, 2.5 cm box, or 10 cm target circle).",
        influence = "Calibrates the exact pixel-to-inch/cm ratio of your photo, enabling sub-millimeter accurate group diameter, MOA, and MRAD calculation.",
        recommendations = "Draw a line between two points of known length on your target grid and select that exact reference length.",
        getItemSpecs = { item ->
            if (item != null) {
                "Active Pick: Reference Length of $item\n• Scaling: All impact offsets, group sizes, and mean radius will be calculated relative to this exact $item distance."
            } else null
        }
    )

    val RISER_HEIGHT = ParameterExplanation(
        title = "Optic Riser Height",
        whatIsIt = "The height offset of your red dot or scope optical center line above the receiver/sight baseline.",
        influence = "Crucial for short-range height-over-bore trajectory calculation. Determines mechanical hold-over at close quarters vs zero distance.",
        recommendations = "Use +0.36\" for standard lower 1/3 mounts, +0.72\" for 1.93\" mounts, or +1.05\" for Unity FAST 2.26\" mounts.",
        getItemSpecs = { item ->
            when (item) {
                0.00f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0f } -> "Active Pick: Riser Absent (0.0\")\n• Sight Height: Standard baseline (~1.5\" - 2.6\" above bore center line)."
                0.20f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.20f } -> "Active Pick: Absolute Cowitness (+0.20\")\n• Sight Height: +0.20\" above receiver baseline. Iron sights align in center of optic."
                0.36f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.36f } -> "Active Pick: Lower 1/3 Cowitness (+0.36\")\n• Sight Height: +0.36\" above receiver baseline. Most popular standard AR-15 mount."
                0.49f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.49f } -> "Active Pick: Badger C1 1.70\" (+0.49\")\n• Sight Height: +0.49\" above receiver baseline. Enhanced ergonomic chin-weld."
                0.72f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 0.72f } -> "Active Pick: 1.93\" Tall Mount (+0.72\")\n• Sight Height: +0.72\" above receiver baseline. Heads-up posture mount."
                1.05f, RiserPreset.PRESETS.firstOrNull { it.heightInches == 1.05f } -> "Active Pick: 2.26\" Unity FAST (+1.05\")\n• Sight Height: +1.05\" above receiver baseline. Optimized for night vision and gas masks."
                is Float -> "Active Pick: Custom Riser +${item}\"\n• Sight Height: Receiver baseline + ${item} inches above bore line."
                else -> null
            }
        }
    )

    val CALIBER = ParameterExplanation(
        title = "Caliber",
        whatIsIt = "The bullet diameter for the projectile being shot (e.g. 5.56mm / .223, 9mm Luger, .308 Win, 6.5 Creedmoor).",
        influence = "Scales the physical shot hole overlay graphic on your target image and determines aerodynamic drag parameters.",
        recommendations = "Match to the exact caliber marked on your ammunition box.",
        getItemSpecs = { item ->
            when (item) {
                CaliberPreset.CAL_9MM -> "Active Pick: 9mm Luger\n• Bullet Diameter: 0.355 inches (9.02 mm)\n• Visual Overlay: Shot impact circles drawn at exact 9mm scale."
                CaliberPreset.CAL_223_REM -> "Active Pick: .223 Rem / 5.56mm NATO\n• Bullet Diameter: 0.224 inches (5.70 mm)\n• Visual Overlay: Shot impact circles drawn at exact 5.56mm scale."
                CaliberPreset.CAL_308_WIN -> "Active Pick: .308 Win / 7.62mm NATO\n• Bullet Diameter: 0.308 inches (7.82 mm)\n• Visual Overlay: Shot impact circles drawn at exact 7.62mm scale."
                CaliberPreset.CAL_65_CREEDMOOR -> "Active Pick: 6.5mm Creedmoor\n• Bullet Diameter: 0.264 inches (6.71 mm)\n• Visual Overlay: Shot impact circles drawn at exact 6.5mm scale."
                CaliberPreset.CAL_22LR -> "Active Pick: .22 LR\n• Bullet Diameter: 0.223 inches (5.68 mm)\n• Visual Overlay: Shot impact circles drawn at exact .22 LR scale."
                CaliberPreset.CAL_762_39 -> "Active Pick: 7.62x39mm\n• Bullet Diameter: 0.311 inches (7.90 mm)\n• Visual Overlay: Shot impact circles drawn at exact 7.62x39 scale."
                CaliberPreset.CAL_300_BLK -> "Active Pick: .300 AAC Blackout\n• Bullet Diameter: 0.308 inches (7.82 mm)\n• Visual Overlay: Shot impact circles drawn at exact .300 BLK scale."
                CaliberPreset.CAL_12GA_SLUG -> "Active Pick: 12 Gauge Slug\n• Bullet Diameter: 0.729 inches (18.5 mm)\n• Visual Overlay: Shot impact circles drawn at exact 12 gauge slug scale."
                else -> null
            }
        }
    )

    val TURRET_INCREMENT = ParameterExplanation(
        title = "Scope Turret Clicks",
        whatIsIt = "The angular adjustment value of 1 click on your scope or red dot elevation/windage turrets (e.g. 0.1 MIL, 1/4 MOA).",
        influence = "Calculates the exact number of turret clicks required to shift your shot group center to the target bullseye.",
        recommendations = "Check scope elevation turret cap: 0.1 MIL (1 cm @ 100m) or 1/4 MOA (0.25\" @ 100yd).",
        getItemSpecs = { item ->
            when (item) {
                TurretIncrement.MIL_TENTH -> "Active Pick: 0.1 MIL (MRAD)\n• Click Value: 1 click = 0.1 mrad\n• Impact Shift: 1.0 cm at 100 meters (0.36 inches at 100 yards)."
                TurretIncrement.MOA_QUARTER -> "Active Pick: 1/4 MOA\n• Click Value: 1 click = 0.25 MOA\n• Impact Shift: 0.26 inches at 100 yards (0.73 cm at 100 meters)."
                TurretIncrement.MOA_HALF -> "Active Pick: 1/2 MOA\n• Click Value: 1 click = 0.50 MOA\n• Impact Shift: 0.52 inches at 100 yards (1.45 cm at 100 meters)."
                TurretIncrement.MOA_EIGHTH -> "Active Pick: 1/8 MOA\n• Click Value: 1 click = 0.125 MOA\n• Impact Shift: 0.13 inches at 100 yards (0.36 cm at 100 meters)."
                TurretIncrement.MIL_HALF_TENTH -> "Active Pick: 0.05 MIL\n• Click Value: 1 click = 0.05 mrad\n• Impact Shift: 0.5 cm at 100 meters (0.18 inches at 100 yards)."
                else -> null
            }
        }
    )

    val TARGET_DISTANCE = ParameterExplanation(
        title = "Target Distance",
        whatIsIt = "The line-of-sight distance from rifle muzzle to the target paper (e.g. 100 yards, 300 meters).",
        influence = "Scales angular group spread (MOA / MRAD) and computes trajectory drop, velocity decay, and flight time at range.",
        recommendations = "Use 100 yards / meters for precision rifle group testing or 25-50 yards for tactical carbine zeroing.",
        getItemSpecs = { item ->
            val dist = when (item) {
                is Float -> item.roundToInt()
                is Number -> item.toInt()
                else -> null
            }
            if (dist != null) {
                val moaInches = "%.2f".format(dist * 0.01047f)
                val mradCm = "%.1f".format(dist * 0.1f)
                "Active Pick: Target Range @ $dist units\n• 1 MOA Group Size: $moaInches inches\n• 1 MRAD Group Size: $mradCm cm"
            } else null
        }
    )

    val ZERO_DISTANCE = ParameterExplanation(
        title = "Zero Distance",
        whatIsIt = "The range at which bullet point-of-impact intersects sight line point-of-aim with zero vertical correction.",
        influence = "Establishes baseline point of aim for the trajectory curve. Trajectory shows rise above line of sight before zero range and drop beyond it.",
        recommendations = "50yd / 200yd zero for AR-15 5.56 NATO rifles; 100yd zero for precision bolt-action scopes.",
        getItemSpecs = { item ->
            val dist = when (item) {
                is Float -> item.toInt()
                is Number -> item.toInt()
                else -> null
            }
            when (dist) {
                25 -> "Active Pick: 25 Yard Zero\n• Trajectory: Close-range zero. Bullet trajectory rises significantly (~5-6 inches high) at 100-150 yards."
                50 -> "Active Pick: 50 Yard Zero\n• Trajectory: Modern AR-15 combat zero. Bullet crosses sight line at 50yd and re-intersects at ~200yd (±2 inches trajectory window)."
                100 -> "Active Pick: 100 Yard Zero\n• Trajectory: Precision scope zero. Bullet reaches apex near 100yd (all long-range corrections are UP holds)."
                200 -> "Active Pick: 200 Yard Zero\n• Trajectory: Flat hunting zero. Maximum point-blank range for medium caliber rifles."
                300 -> "Active Pick: 300 Yard Zero\n• Trajectory: Long-range zero. Bullet trajectory arcs ~6-8 inches high at mid-range 150 yards."
                else -> if (dist != null) "Active Pick: Zero Distance @ $dist units\n• Trajectory zero reference baseline set to $dist units." else null
            }
        }
    )

    val UNIT_SYSTEM = ParameterExplanation(
        title = "Unit System",
        whatIsIt = "The system of measurement units used throughout the application (Imperial: Yards, Inches, MOA vs Metric: Meters, Centimeters, MRAD).",
        influence = "Determines display units in trajectory data grids, chart axes, click output metrics, and export cards.",
        recommendations = "Choose Imperial for MOA scopes and Yard ranges, or Metric for MRAD scopes and Meter ranges.",
        getItemSpecs = { item ->
            when (item) {
                TrajectoryUnitSystem.IMPERIAL -> "Active Pick: Imperial System\n• Range Unit: Yards (yd)\n• Measurement Unit: Inches (in)\n• Angular Unit: Minutes of Angle (MOA)"
                TrajectoryUnitSystem.METRIC -> "Active Pick: Metric System\n• Range Unit: Meters (m)\n• Measurement Unit: Centimeters (cm)\n• Angular Unit: Milliradian (MRAD)"
                else -> null
            }
        }
    )

    val AMMO_PRESET = ParameterExplanation(
        title = "Ammo Trajectory Preset",
        whatIsIt = "A pre-configured ammunition profile containing projectile mass, muzzle velocity, and G1 ballistic coefficient.",
        influence = "Drives aerodynamic flight equations, trajectory drop curves, remaining velocity, energy decay, and wind drift calculation.",
        recommendations = "Select 5.56 NATO M193 for 55gr AR-15 ammo or 6.5 Creedmoor for long-range match ammunition.",
        getItemSpecs = { item ->
            when (item) {
                AmmoTrajectoryPreset.NATO_556_M193 -> "Active Pick: 5.56 NATO (55gr M193)\n• Muzzle Velocity: 975 m/s (3,200 fps)\n• Ballistic Coefficient G1: 0.243\n• Sight Height Baseline: 2.60\""
                AmmoTrajectoryPreset.NATO_556_M855 -> "Active Pick: 5.56 NATO (62gr M855)\n• Muzzle Velocity: 930 m/s (3,050 fps)\n• Ballistic Coefficient G1: 0.304\n• Sight Height Baseline: 2.60\""
                AmmoTrajectoryPreset.WIN_308_M118LR -> "Active Pick: .308 Win (175gr M118LR)\n• Muzzle Velocity: 790 m/s (2,590 fps)\n• Ballistic Coefficient G1: 0.496\n• Sight Height Baseline: 1.50\""
                AmmoTrajectoryPreset.AK_762_39 -> "Active Pick: 7.62x39mm (123gr FMJ)\n• Muzzle Velocity: 710 m/s (2,330 fps)\n• Ballistic Coefficient G1: 0.294\n• Sight Height Baseline: 1.90\""
                AmmoTrajectoryPreset.BLK_300_SUPER -> "Active Pick: .300 BLK Supersonic (125gr)\n• Muzzle Velocity: 675 m/s (2,215 fps)\n• Ballistic Coefficient G1: 0.320\n• Sight Height Baseline: 2.60\""
                AmmoTrajectoryPreset.BLK_300_SUB -> "Active Pick: .300 BLK Subsonic (220gr)\n• Muzzle Velocity: 315 m/s (1,030 fps)\n• Ballistic Coefficient G1: 0.450\n• Sight Height Baseline: 2.60\""
                AmmoTrajectoryPreset.CREEDMOOR_65 -> "Active Pick: 6.5 Creedmoor (140gr ELD)\n• Muzzle Velocity: 825 m/s (2,700 fps)\n• Ballistic Coefficient G1: 0.625\n• Sight Height Baseline: 1.50\""
                AmmoTrajectoryPreset.LUGER_9MM -> "Active Pick: 9mm Luger (115gr FMJ)\n• Muzzle Velocity: 360 m/s (1,180 fps)\n• Ballistic Coefficient G1: 0.145\n• Sight Height Baseline: 1.10\""
                AmmoTrajectoryPreset.RIMFIRE_22LR -> "Active Pick: .22 LR (40gr LRN)\n• Muzzle Velocity: 330 m/s (1,080 fps)\n• Ballistic Coefficient G1: 0.125\n• Sight Height Baseline: 1.50\""
                else -> null
            }
        }
    )
}
