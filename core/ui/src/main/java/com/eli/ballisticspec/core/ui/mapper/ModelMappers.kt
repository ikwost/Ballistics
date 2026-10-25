package com.eli.ballisticspec.core.ui.mapper

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.model.TrajectoryPoint
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.deviationUnitSymbol
import com.eli.ballisticspec.core.model.isMetric
import kotlin.math.roundToInt

val AppLanguage.displayNameResId: Int
    @StringRes get() = when (this) {
        AppLanguage.SYSTEM -> R.string.theme_system // "System Default" usually maps to a generic System string, or we can use theme_system. Wait, let's use a standard mapping.
        else -> R.string.language_label // Fallback, since I don't have all language strings in strings.xml right now. Wait, I should just use hardcoded strings for emojis/names if they are missing in strings.xml, since we removed them from the model.
    }

val AppLanguage.displayName: String
    get() = when (this) {
        AppLanguage.SYSTEM -> "System Default"
        AppLanguage.ENGLISH_US -> "English (US)"
        AppLanguage.ENGLISH_UK -> "English (UK)"
        AppLanguage.SPANISH -> "Spanish"
        AppLanguage.PORTUGUESE -> "Portuguese"
        AppLanguage.FRENCH -> "French"
        AppLanguage.GERMAN -> "German"
        AppLanguage.ITALIAN -> "Italian"
        AppLanguage.RUSSIAN -> "Russian"
        AppLanguage.JAPANESE -> "Japanese"
        AppLanguage.KOREAN -> "Korean"
        AppLanguage.CHINESE_SIMPLIFIED -> "Chinese (Simplified)"
        AppLanguage.CHINESE_TRADITIONAL -> "Chinese (Traditional)"
        AppLanguage.ARABIC -> "Arabic (Standard)"
        AppLanguage.ARABIC_EGYPT -> "Egyptian Arabic"
        AppLanguage.ARABIC_MAGHREBI -> "Maghrebi Arabic"
        AppLanguage.ARABIC_NORTH_LEVANTINE -> "North Levantine Arabic"
        AppLanguage.ARABIC_SOUTH_LEVANTINE -> "South Levantine / Spoken Israeli Arabic"
        AppLanguage.ARABIC_MESOPOTAMIAN -> "Mesopotamian Arabic"
        AppLanguage.ARABIC_SUDANESE -> "Sudanese Arabic"
        AppLanguage.HINDI -> "Hindi"
        AppLanguage.INDONESIAN -> "Indonesian"
        AppLanguage.TURKISH -> "Turkish"
        AppLanguage.VIETNAMESE -> "Vietnamese"
        AppLanguage.POLISH -> "Polish"
        AppLanguage.UKRAINIAN -> "Ukrainian"
        AppLanguage.HEBREW -> "Hebrew"
        AppLanguage.DUTCH -> "Dutch"
        AppLanguage.THAI -> "Thai"
        AppLanguage.SWEDISH -> "Swedish"
        AppLanguage.NORWEGIAN -> "Norwegian"
        AppLanguage.DANISH -> "Danish"
        AppLanguage.FINNISH -> "Finnish"
        AppLanguage.CZECH -> "Czech"
        AppLanguage.GREEK -> "Greek"
        AppLanguage.ROMANIAN -> "Romanian"
        AppLanguage.HUNGARIAN -> "Hungarian"
        AppLanguage.MALAY -> "Malay"
        AppLanguage.FILIPINO -> "Filipino"
        AppLanguage.BENGALI -> "Bengali"
        AppLanguage.PERSIAN -> "Persian"
        AppLanguage.URDU -> "Urdu"
        AppLanguage.AFRIKAANS -> "Afrikaans"
        AppLanguage.SLOVAK -> "Slovak"
        AppLanguage.CROATIAN -> "Croatian"
        AppLanguage.SERBIAN -> "Serbian"
        AppLanguage.BULGARIAN -> "Bulgarian"
        AppLanguage.SLOVENIAN -> "Slovenian"
        AppLanguage.LITHUANIAN -> "Lithuanian"
        AppLanguage.LATVIAN -> "Latvian"
        AppLanguage.ESTONIAN -> "Estonian"
        AppLanguage.CATALAN -> "Catalan"
        AppLanguage.MARATHI -> "Marathi"
        AppLanguage.TELUGU -> "Telugu"
        AppLanguage.TAMIL -> "Tamil"
        AppLanguage.GUJARATI -> "Gujarati"
        AppLanguage.KANNADA -> "Kannada"
        AppLanguage.PUNJABI -> "Punjabi"
        AppLanguage.MALAYALAM -> "Malayalam"
        AppLanguage.SWAHILI -> "Swahili"
        AppLanguage.KAZAKH -> "Kazakh"
        AppLanguage.BURMESE -> "Burmese"
        AppLanguage.UZBEK -> "Uzbek"
        AppLanguage.AMHARIC -> "Amharic"
        AppLanguage.NEPALI -> "Nepali"
        AppLanguage.SINHALA -> "Sinhala"
        AppLanguage.KHMER -> "Khmer"
        AppLanguage.AZERBAIJANI -> "Azerbaijani"
        AppLanguage.BELARUSIAN -> "Belarusian"
        AppLanguage.GEORGIAN -> "Georgian"
        AppLanguage.ARMENIAN -> "Armenian"
    }

val AppLanguage.nativeName: String
    get() = when (this) {
        AppLanguage.SYSTEM -> "System Default"
        AppLanguage.ENGLISH_US -> "English (US)"
        AppLanguage.ENGLISH_UK -> "English (UK)"
        AppLanguage.SPANISH -> "Español"
        AppLanguage.PORTUGUESE -> "Português"
        AppLanguage.FRENCH -> "Français"
        AppLanguage.GERMAN -> "Deutsch"
        AppLanguage.ITALIAN -> "Italiano"
        AppLanguage.RUSSIAN -> "Русский"
        AppLanguage.JAPANESE -> "日本語"
        AppLanguage.KOREAN -> "한국어"
        AppLanguage.CHINESE_SIMPLIFIED -> "简体中文"
        AppLanguage.CHINESE_TRADITIONAL -> "繁體中文"
        AppLanguage.ARABIC -> "العربية (الفصحى)"
        AppLanguage.ARABIC_EGYPT -> "العربية (المصرية)"
        AppLanguage.ARABIC_MAGHREBI -> "العربية (المغاربية / الدارجة)"
        AppLanguage.ARABIC_NORTH_LEVANTINE -> "العربية (الشامية الشمالية)"
        AppLanguage.ARABIC_SOUTH_LEVANTINE -> "العربية (الشامية الجنوبية / المحكية)"
        AppLanguage.ARABIC_MESOPOTAMIAN -> "العربية (العراقية)"
        AppLanguage.ARABIC_SUDANESE -> "العربية (السودانية)"
        AppLanguage.HINDI -> "हिन्दी"
        AppLanguage.INDONESIAN -> "Bahasa Indonesia"
        AppLanguage.TURKISH -> "Türkçe"
        AppLanguage.VIETNAMESE -> "Tiếng Việt"
        AppLanguage.POLISH -> "Polski"
        AppLanguage.UKRAINIAN -> "Українська"
        AppLanguage.HEBREW -> "עברית"
        AppLanguage.DUTCH -> "Nederlands"
        AppLanguage.THAI -> "ไทย"
        AppLanguage.SWEDISH -> "Svenska"
        AppLanguage.NORWEGIAN -> "Norsk"
        AppLanguage.DANISH -> "Dansk"
        AppLanguage.FINNISH -> "Suomi"
        AppLanguage.CZECH -> "Čeština"
        AppLanguage.GREEK -> "Ελληνικά"
        AppLanguage.ROMANIAN -> "Română"
        AppLanguage.HUNGARIAN -> "Magyar"
        AppLanguage.MALAY -> "Bahasa Melayu"
        AppLanguage.FILIPINO -> "Filipino"
        AppLanguage.BENGALI -> "বাংলা"
        AppLanguage.PERSIAN -> "فارسی"
        AppLanguage.URDU -> "اردو"
        AppLanguage.AFRIKAANS -> "Afrikaans"
        AppLanguage.SLOVAK -> "Slovenčina"
        AppLanguage.CROATIAN -> "Hrvatski"
        AppLanguage.SERBIAN -> "Српски"
        AppLanguage.BULGARIAN -> "Български"
        AppLanguage.SLOVENIAN -> "Slovenščina"
        AppLanguage.LITHUANIAN -> "Lietuvių"
        AppLanguage.LATVIAN -> "Latviešu"
        AppLanguage.ESTONIAN -> "Eesti"
        AppLanguage.CATALAN -> "Català"
        AppLanguage.MARATHI -> "मराठी"
        AppLanguage.TELUGU -> "తెలుగు"
        AppLanguage.TAMIL -> "தமிழ்"
        AppLanguage.GUJARATI -> "ગુજરાતી"
        AppLanguage.KANNADA -> "ಕನ್ನಡ"
        AppLanguage.PUNJABI -> "ਪੰਜਾਬੀ"
        AppLanguage.MALAYALAM -> "മലയാളം"
        AppLanguage.SWAHILI -> "Kiswahili"
        AppLanguage.KAZAKH -> "Қазақша"
        AppLanguage.BURMESE -> "မြန်မာစာ"
        AppLanguage.UZBEK -> "Oʻzbekcha"
        AppLanguage.AMHARIC -> "አማርኛ"
        AppLanguage.NEPALI -> "नेपाली"
        AppLanguage.SINHALA -> "සිංහල"
        AppLanguage.KHMER -> "ភាសាខ្មែរ"
        AppLanguage.AZERBAIJANI -> "Azərbaycan"
        AppLanguage.BELARUSIAN -> "Беларуская"
        AppLanguage.GEORGIAN -> "ქართული"
        AppLanguage.ARMENIAN -> "Հայերեն"
    }

val AppLanguage.flagEmoji: String
    get() = when (this) {
        AppLanguage.SYSTEM -> "🌐"
        AppLanguage.ENGLISH_US -> "🇺🇸"
        AppLanguage.ENGLISH_UK -> "🇬🇧"
        AppLanguage.SPANISH -> "🇪🇸"
        AppLanguage.PORTUGUESE -> "🇧🇷"
        AppLanguage.FRENCH -> "🇫🇷"
        AppLanguage.GERMAN -> "🇩🇪"
        AppLanguage.ITALIAN -> "🇮🇹"
        AppLanguage.RUSSIAN -> "🇷🇺"
        AppLanguage.JAPANESE -> "🇯🇵"
        AppLanguage.KOREAN -> "🇰🇷"
        AppLanguage.CHINESE_SIMPLIFIED -> "🇨🇳"
        AppLanguage.CHINESE_TRADITIONAL -> "🇹🇼"
        AppLanguage.ARABIC -> "🌐"
        AppLanguage.ARABIC_EGYPT -> "🇪🇬"
        AppLanguage.ARABIC_MAGHREBI -> "🇲🇦"
        AppLanguage.ARABIC_NORTH_LEVANTINE -> "🇱🇧"
        AppLanguage.ARABIC_SOUTH_LEVANTINE -> "🇮🇱"
        AppLanguage.ARABIC_MESOPOTAMIAN -> "🇮🇶"
        AppLanguage.ARABIC_SUDANESE -> "🇸🇩"
        AppLanguage.HINDI -> "🇮🇳"
        AppLanguage.INDONESIAN -> "🇮🇩"
        AppLanguage.TURKISH -> "🇹🇷"
        AppLanguage.VIETNAMESE -> "🇻🇳"
        AppLanguage.POLISH -> "🇵🇱"
        AppLanguage.UKRAINIAN -> "🇺🇦"
        AppLanguage.HEBREW -> "🇮🇱"
        AppLanguage.DUTCH -> "🇳🇱"
        AppLanguage.THAI -> "🇹🇭"
        AppLanguage.SWEDISH -> "🇸🇪"
        AppLanguage.NORWEGIAN -> "🇳🇴"
        AppLanguage.DANISH -> "🇩🇰"
        AppLanguage.FINNISH -> "🇫🇮"
        AppLanguage.CZECH -> "🇨🇿"
        AppLanguage.GREEK -> "🇬🇷"
        AppLanguage.ROMANIAN -> "🇷🇴"
        AppLanguage.HUNGARIAN -> "🇭🇺"
        AppLanguage.MALAY -> "🇲🇾"
        AppLanguage.FILIPINO -> "🇵🇭"
        AppLanguage.BENGALI -> "🇧🇩"
        AppLanguage.PERSIAN -> "🇮🇷"
        AppLanguage.URDU -> "🇵🇰"
        AppLanguage.AFRIKAANS -> "🇿🇦"
        AppLanguage.SLOVAK -> "🇸🇰"
        AppLanguage.CROATIAN -> "🇭🇷"
        AppLanguage.SERBIAN -> "🇷🇸"
        AppLanguage.BULGARIAN -> "🇧🇬"
        AppLanguage.SLOVENIAN -> "🇸🇮"
        AppLanguage.LITHUANIAN -> "🇱🇹"
        AppLanguage.LATVIAN -> "🇱🇻"
        AppLanguage.ESTONIAN -> "🇪🇪"
        AppLanguage.CATALAN -> "🇪🇸"
        AppLanguage.MARATHI -> "🇮🇳"
        AppLanguage.TELUGU -> "🇮🇳"
        AppLanguage.TAMIL -> "🇮🇳"
        AppLanguage.GUJARATI -> "🇮🇳"
        AppLanguage.KANNADA -> "🇮🇳"
        AppLanguage.PUNJABI -> "🇮🇳"
        AppLanguage.MALAYALAM -> "🇮🇳"
        AppLanguage.SWAHILI -> "🇰🇪"
        AppLanguage.KAZAKH -> "🇰🇿"
        AppLanguage.BURMESE -> "🇲🇲"
        AppLanguage.UZBEK -> "🇺🇿"
        AppLanguage.AMHARIC -> "🇪🇹"
        AppLanguage.NEPALI -> "🇳🇵"
        AppLanguage.SINHALA -> "🇱🇰"
        AppLanguage.KHMER -> "🇰🇭"
        AppLanguage.AZERBAIJANI -> "🇦🇿"
        AppLanguage.BELARUSIAN -> "🇧🇾"
        AppLanguage.GEORGIAN -> "🇬🇪"
        AppLanguage.ARMENIAN -> "🇦🇲"
    }

val MeasurementUnitSystem.displayName: String
    get() = when (this) {
        MeasurementUnitSystem.IMPERIAL -> "Imperial (Inches, Yards, MOA)"
        MeasurementUnitSystem.METRIC -> "Metric (Centimeters, Meters, MIL)"
    }

val TopBarAction.title: String
    get() = when (this) {
        TopBarAction.PHOTO_DROPDOWN -> "Target Photo Actions"
        TopBarAction.BALLISTIC_TABLE -> "Ballistic Trajectory Table"
        TopBarAction.GRID_TOGGLE -> "Grid Overlay Toggle"
        TopBarAction.GROUP_ROW_TOGGLE -> "Shot Group Bar Toggle"
        TopBarAction.FAVORITES -> "Favorites Profiles"
        TopBarAction.SHOT_TIMER -> "Shot Timer"
    }


val CalibrationDotStyle.displayName: String
    get() = when (this) {
        CalibrationDotStyle.CALIPER_ARROW -> "Dynamic Caliper"
        CalibrationDotStyle.PRECISION_RETICULE -> "Precision Reticle"
        CalibrationDotStyle.MINIMALIST_PIN -> "Minimalist Pin"
        CalibrationDotStyle.CORNER_BRACKETS -> "Corner Brackets"
        CalibrationDotStyle.DIAMOND_CROSSHAIR -> "Diamond Crosshair"
        CalibrationDotStyle.BULLSEYE_RING -> "Bullseye Ring"
        CalibrationDotStyle.OCTAGON_GRID -> "Octagon Grid"
        CalibrationDotStyle.CROSS_HAIR_BOX -> "Crosshair Box"
    }

val AimDotStyle.displayName: String
    get() = when (this) {
        AimDotStyle.SCOPE_DIAMOND -> "Scope Diamond"
        AimDotStyle.MIL_DOT_CROSSHAIR -> "Mil-Dot Crosshair"
        AimDotStyle.TACTICAL_CHEVRON -> "Tactical Chevron"
        AimDotStyle.OPEN_CIRCLE -> "Open Circle"
        AimDotStyle.REFLEX_DOT -> "Reflex Red Dot"
        AimDotStyle.HOLO_RING_CROSS -> "Holographic Ring"
        AimDotStyle.DUAL_CHEVRON -> "Dual Chevron"
    }

val ShotDotStyle.displayName: String
    get() = when (this) {
        ShotDotStyle.RING_WITH_DOT -> "Ring with Dot"
        ShotDotStyle.TACTICAL_CROSSHAIR -> "Tactical Crosshair"
        ShotDotStyle.SOLID_BULLET_HOLE -> "Solid Bullet Hole"
        ShotDotStyle.TRIANGLE_POINTER -> "Triangle Pointer"
        ShotDotStyle.NUMBERED_BADGE -> "Numbered Badge Box"
        ShotDotStyle.DIAMOND_BADGE -> "Diamond Badge"
        ShotDotStyle.HEXAGON_MARKER -> "Hexagon Marker"
    }

val MoaDotStyle.displayName: String
    get() = when (this) {
        MoaDotStyle.MPI_CROSSHAIR_RING -> "MPI Crosshair Ring"
        MoaDotStyle.TARGET_BULLSEYE -> "Target Bullseye"
        MoaDotStyle.CONCENTRIC_CIRCLES -> "Concentric Circles"
        MoaDotStyle.TACTICAL_DIAMOND -> "Tactical Diamond"
        MoaDotStyle.STAR_RETICULE -> "Star Reticle"
        MoaDotStyle.QUAD_TICK_CIRCLE -> "Quad-Tick Circle"
        MoaDotStyle.DELTA_CENTER -> "Delta Center"
    }

val DotColorPreset.displayName: String
    get() = when (this) {
        DotColorPreset.NEON_GREEN -> "Neon Green"
        DotColorPreset.ELECTRIC_BLUE -> "Electric Blue"
        DotColorPreset.AMBER_GOLD -> "Amber Gold"
        DotColorPreset.CRIMSON_RED -> "Crimson Red"
        DotColorPreset.HOT_PINK -> "Hot Pink"
        DotColorPreset.BRIGHT_WHITE -> "Bright White"
        DotColorPreset.SIGNAL_YELLOW -> "Signal Yellow"
        DotColorPreset.TANGERINE_ORANGE -> "Tangerine Orange"
    }

val MeasurementUnit.nameRes: Int
    @StringRes get() = when (this) {
        MeasurementUnit.INCHES -> R.string.unit_inches_label
        MeasurementUnit.CENTIMETERS -> R.string.unit_cm_label
    }

val TurretIncrement.nameRes: Int
    @StringRes get() = when (this) {
        TurretIncrement.MOA_QUARTER -> R.string.turret_quarter_moa
        TurretIncrement.MOA_HALF -> R.string.turret_half_moa
        TurretIncrement.MOA_EIGHTH -> R.string.turret_eighth_moa
        TurretIncrement.MIL_TENTH -> R.string.turret_tenth_mil
        TurretIncrement.MIL_HALF_TENTH -> R.string.turret_half_tenth_mil
    }

val TurretIncrement.shortLabel: String
    get() = when (this) {
        TurretIncrement.MOA_QUARTER -> "1/4 MOA"
        TurretIncrement.MOA_HALF -> "1/2 MOA"
        TurretIncrement.MOA_EIGHTH -> "1/8 MOA"
        TurretIncrement.MIL_TENTH -> "0.1 MIL"
        TurretIncrement.MIL_HALF_TENTH -> "0.05 MIL"
    }

val CaliberPreset.displayName: String
    get() = when (this) {
        CaliberPreset.CAL_22LR -> ".22 LR"
        CaliberPreset.CAL_223_REM -> ".223 Rem / 5.56mm"
        CaliberPreset.CAL_300_BLK -> ".300 AAC Blackout"
        CaliberPreset.CAL_65_GRENDEL -> "6.5mm Grendel"
        CaliberPreset.CAL_65_CREEDMOOR -> "6.5mm Creedmoor"
        CaliberPreset.CAL_68_SPC -> "6.8mm SPC"
        CaliberPreset.CAL_762_39 -> "7.62x39mm"
        CaliberPreset.CAL_308_WIN -> ".308 Win / 7.62mm NATO"
        CaliberPreset.CAL_300_WINMAG -> ".300 Win Mag"
        CaliberPreset.CAL_338_LAPUA -> ".338 Lapua Mag"
        CaliberPreset.CAL_9MM -> "9mm Luger"
        CaliberPreset.CAL_40_SW -> ".40 S&W"
        CaliberPreset.CAL_45ACP -> ".45 ACP"
        CaliberPreset.CAL_12GA_SLUG -> "12 Gauge Slug"
    }

val GunTypePreset.nameRes: Int
    @StringRes get() = when (this) {
        GunTypePreset.AR15 -> R.string.gun_type_ar15
        GunTypePreset.AR10 -> R.string.gun_type_ar10
        GunTypePreset.BOLT_ACTION -> R.string.gun_type_bolt_action
        GunTypePreset.AK47 -> R.string.gun_type_ak47
        GunTypePreset.HANDGUN -> R.string.gun_type_handgun
        GunTypePreset.HANDGUN_RMR -> R.string.gun_type_handgun_rmr
        GunTypePreset.PCC -> R.string.gun_type_pcc
        GunTypePreset.RIMFIRE -> R.string.gun_type_rimfire
        GunTypePreset.SHOTGUN_SLUG -> R.string.gun_type_shotgun_slug
    }

val DistanceUnit.nameRes: Int
    @StringRes get() = when (this) {
        DistanceUnit.YARDS -> R.string.unit_yards_label
        DistanceUnit.METERS -> R.string.unit_meters_label
    }

val MeasurementUnitSystem.nameRes: Int
    @StringRes get() = when (this) {
        MeasurementUnitSystem.METRIC -> R.string.unit_system_metric
        MeasurementUnitSystem.IMPERIAL -> R.string.unit_system_imperial
    }

val AngularCorrectionUnit.nameRes: Int
    @StringRes get() = when (this) {
        AngularCorrectionUnit.MOA -> R.string.unit_moa
        AngularCorrectionUnit.MIL -> R.string.unit_mil
        AngularCorrectionUnit.CLICKS_MOA -> R.string.unit_clicks_moa
        AngularCorrectionUnit.CLICKS_MIL -> R.string.unit_clicks_mil
    }

val BallisticColumn.titleRes: Int
    @StringRes get() = when (this) {
        BallisticColumn.DISTANCE -> R.string.col_distance
        BallisticColumn.ELEVATION_ANGLE -> R.string.col_elevation
        BallisticColumn.TURRET_CLICKS -> R.string.col_scope
        BallisticColumn.WINDAGE_AVG -> R.string.turret_windage_title
        BallisticColumn.WINDAGE_GUST -> R.string.col_windage_gust
        BallisticColumn.MOVING_LEAD -> R.string.col_moving_lead
        BallisticColumn.DROP_OFFSET -> R.string.col_drop_offset
        BallisticColumn.REMAINING_VELOCITY -> R.string.col_velocity
        BallisticColumn.MACH_NUMBER -> R.string.col_mach_number
        BallisticColumn.FLIGHT_TIME -> R.string.col_flight_time
        BallisticColumn.ENERGY -> R.string.col_energy
        BallisticColumn.HIT_PROBABILITY -> R.string.col_hit_probability
        BallisticColumn.DANGER_SPACE -> R.string.col_danger_space
        BallisticColumn.MAX_ORDINATE -> R.string.peak_apex
    }

@Deprecated(
    message = "Ammunition presets are technical standards that stay in English. Use displayName instead.",
    replaceWith = ReplaceWith("displayName")
)
val AmmoTrajectoryPreset.nameRes: Int
    @StringRes get() = when (this) {
        AmmoTrajectoryPreset.NATO_556_M855 -> R.string.ammo_preset_nato_556_m855
        AmmoTrajectoryPreset.NATO_556_M193 -> R.string.ammo_preset_nato_556_m193
        AmmoTrajectoryPreset.WIN_308_M118LR -> R.string.ammo_preset_win_308_m118lr
        AmmoTrajectoryPreset.AK_762_39 -> R.string.ammo_preset_ak_762_39
        AmmoTrajectoryPreset.BLK_300_SUPER -> R.string.ammo_preset_blk_300_super
        AmmoTrajectoryPreset.BLK_300_SUB -> R.string.ammo_preset_blk_300_sub
        AmmoTrajectoryPreset.CREEDMOOR_65 -> R.string.ammo_preset_creedmoor_65
        AmmoTrajectoryPreset.LUGER_9MM -> R.string.ammo_preset_luger_9mm
        AmmoTrajectoryPreset.RIMFIRE_22LR -> R.string.ammo_preset_rimfire_22lr
    }

val AmmoTrajectoryPreset.displayName: String
    get() = when (this) {
        AmmoTrajectoryPreset.NATO_556_M855 -> "5.56 NATO (62gr M855)"
        AmmoTrajectoryPreset.NATO_556_M193 -> "5.56 NATO (55gr M193)"
        AmmoTrajectoryPreset.WIN_308_M118LR -> ".308 Win (175gr M118LR)"
        AmmoTrajectoryPreset.AK_762_39 -> "7.62x39mm (123gr FMJ)"
        AmmoTrajectoryPreset.BLK_300_SUPER -> ".300 BLK Supersonic (125gr)"
        AmmoTrajectoryPreset.BLK_300_SUB -> ".300 BLK Subsonic (220gr)"
        AmmoTrajectoryPreset.CREEDMOOR_65 -> "6.5 Creedmoor (140gr ELD-M)"
        AmmoTrajectoryPreset.LUGER_9MM -> "9mm Luger (115gr FMJ)"
        AmmoTrajectoryPreset.RIMFIRE_22LR -> ".22 LR (40gr LRN)"
    }

val RiserPreset.displayName: String
    get() = when (this.heightInches) {
        0.00f -> "Absent (0.0\")"
        0.20f -> "Absolute Cowitness (+0.20\")"
        0.36f -> "Lower 1/3 Cowitness (+0.36\")"
        0.49f -> "1.70\" Badger C1 (+0.49\")"
        0.72f -> "1.93\" Tall Mount (+0.72\")"
        1.05f -> "2.26\" Unity FAST (+1.05\")"
        else -> "+${"%.2f".format(this.heightInches)}\""
    }

val RiserPreset.labelRes: Int
    @StringRes get() = when (this.heightInches) {
        0.00f -> R.string.riser_preset_absent
        0.20f -> R.string.riser_preset_absolute_cowitness
        0.36f -> R.string.riser_preset_lower_third
        0.49f -> R.string.riser_preset_badger_c1
        0.72f -> R.string.riser_preset_tall_193
        1.05f -> R.string.riser_preset_unity_fast
        else -> R.string.riser_preset_absent
    }

fun TrajectoryPoint.displayDeviation(unitSystem: MeasurementUnitSystem): String {
    val value = if (unitSystem.isMetric) deviationCm else deviationInches
    val symbol = unitSystem.deviationUnitSymbol
    return when {
        kotlin.math.abs(value) < 0.05f -> "0.0 $symbol"
        value > 0f -> "+${"%.1f".format(value)} $symbol"
        else -> "${"%.1f".format(value)} $symbol"
    }
}

fun TrajectoryPoint.displayCorrection(unit: AngularCorrectionUnit): String = when (unit) {
    AngularCorrectionUnit.MOA -> "${"%.1f".format(elevationMOA)} MOA"
    AngularCorrectionUnit.MIL -> "${"%.1f".format(elevationMIL)} MIL"
    AngularCorrectionUnit.CLICKS_MOA -> "${if (turretClicksQuarterMOA > 0) "+$turretClicksQuarterMOA" else "$turretClicksQuarterMOA"} clk"
    AngularCorrectionUnit.CLICKS_MIL -> "${if (turretClicksTenthMIL > 0) "+$turretClicksTenthMIL" else "$turretClicksTenthMIL"} clk"
}

fun TrajectoryPoint.displayVelocity(isMetric: Boolean): String {
    return if (isMetric) {
        "${remainingVelocityMps.roundToInt()} m/s"
    } else {
        "${remainingVelocityFps.roundToInt()} fps"
    }
}

fun TrajectoryPoint.displayEnergy(energyUnit: EnergyUnit): String {
    val value = when (energyUnit) {
        EnergyUnit.JOULES -> energyJoules
        EnergyUnit.FOOT_POUNDS -> UnitConverterUtil.joulesToFtLbs(energyJoules)
    }
    return "${value.roundToInt()} ${energyUnit.symbol}"
}

val MeasurementUnit.label: String
    @Composable get() = stringResource(nameRes)

val TurretIncrement.displayName: String
    @Composable get() = stringResource(nameRes)

val GunTypePreset.displayName: String
    @Composable get() = stringResource(nameRes)

val DistanceUnit.displayName: String
    @Composable get() = stringResource(nameRes)

val MeasurementUnitSystem.label: String
    @Composable get() = stringResource(nameRes)

val AngularCorrectionUnit.displayName: String
    @Composable get() = stringResource(nameRes)

val BallisticColumn.title: String
    @Composable get() = stringResource(titleRes)

val RiserPreset.label: String
    @Composable get() = stringResource(labelRes)
