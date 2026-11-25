package com.eli.ballisticspec.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

@Serializable
enum class ThemeMode {
    SYSTEM, LIGHT, DARK, NIGHT_VISION
}

@Serializable
enum class NightVisionColor(val hex: Long) {
    RED(0xFFFF1744),
    CRIMSON(0xFFFF3D57),
    CORAL(0xFFFF5252),
    ORANGE(0xFFFF6D00),
    TANGERINE(0xFFFF9100),
    AMBER(0xFFFFB300),
    GOLD(0xFFFFD600),
    YELLOW(0xFFFFEA00),
    CHARTREUSE(0xFFC6FF00),
    LIME(0xFF76FF03),
    GREEN(0xFF00E676),
    EMERALD(0xFF1DE9B6),
    TEAL(0xFF00BFA5),
    CYAN(0xFF00E5FF),
    SKY(0xFF40C4FF),
    BLUE(0xFF5C9DFF),
    INDIGO(0xFF8C7BFF),
    VIOLET(0xFFBA68FF),
    MAGENTA(0xFFE040FB),
    ROSE(0xFFFF4081),
    WARM_WHITE(0xFFFFF3E0),
    WHITE_PHOSPHOR(0xFFE2F1F8)
}

@Serializable
enum class AppLanguage(val code: String) {
    SYSTEM(""),
    @OptIn(ExperimentalSerializationApi::class)
    @JsonNames("ENGLISH")
    ENGLISH_US("en-US"),
    ENGLISH_UK("en-GB"),
    SPANISH("es"),
    PORTUGUESE("pt"),
    FRENCH("fr"),
    GERMAN("de"),
    ITALIAN("it"),
    RUSSIAN("ru"),
    JAPANESE("ja"),
    KOREAN("ko"),
    CHINESE_SIMPLIFIED("zh-CN"),
    CHINESE_TRADITIONAL("zh-TW"),
    ARABIC("ar"),
    ARABIC_EGYPT("ar-EG"),
    ARABIC_MAGHREBI("ar-MA"),
    ARABIC_NORTH_LEVANTINE("ar-LB"),
    ARABIC_SOUTH_LEVANTINE("ar-IL"),
    ARABIC_MESOPOTAMIAN("ar-IQ"),
    ARABIC_SUDANESE("ar-SD"),
    HINDI("hi"),
    INDONESIAN("in"),
    TURKISH("tr"),
    VIETNAMESE("vi"),
    POLISH("pl"),
    UKRAINIAN("uk"),
    HEBREW("he"),
    DUTCH("nl"),
    THAI("th"),
    SWEDISH("sv"),
    NORWEGIAN("nb"),
    DANISH("da"),
    FINNISH("fi"),
    CZECH("cs"),
    GREEK("el"),
    ROMANIAN("ro"),
    HUNGARIAN("hu"),
    MALAY("ms"),
    FILIPINO("fil"),
    BENGALI("bn"),
    PERSIAN("fa"),
    URDU("ur"),
    AFRIKAANS("af"),
    SLOVAK("sk"),
    CROATIAN("hr"),
    SERBIAN("sr"),
    BULGARIAN("bg"),
    SLOVENIAN("sl"),
    LITHUANIAN("lt"),
    LATVIAN("lv"),
    ESTONIAN("et"),
    CATALAN("ca"),
    MARATHI("mr"),
    TELUGU("te"),
    TAMIL("ta"),
    GUJARATI("gu"),
    KANNADA("kn"),
    PUNJABI("pa"),
    MALAYALAM("ml"),
    SWAHILI("sw"),
    KAZAKH("kk"),
    BURMESE("my"),
    UZBEK("uz"),
    AMHARIC("am"),
    NEPALI("ne"),
    SINHALA("si"),
    KHMER("km"),
    AZERBAIJANI("az"),
    BELARUSIAN("be"),
    GEORGIAN("ka"),
    ARMENIAN("hy");

    companion object {
        @Deprecated("Use ENGLISH_US or ENGLISH_UK", ReplaceWith("AppLanguage.ENGLISH_US"))
        val ENGLISH get() = ENGLISH_US

        fun fromCode(code: String): AppLanguage {
            val normalized = code.trim().replace('_', '-').lowercase()
            val base = normalized.substringBefore("-")

            val exact = entries.firstOrNull { it.code.isNotBlank() && it.code.equals(normalized, ignoreCase = true) }
            if (exact != null) return exact

            when {
                normalized.startsWith("en-gb") || normalized.startsWith("en-uk") -> return ENGLISH_UK
                normalized.startsWith("en") -> return ENGLISH_US
                normalized.startsWith("zh-tw") || normalized.startsWith("zh-hk") || normalized.startsWith("zh-mo") || normalized.contains("hant") -> return CHINESE_TRADITIONAL
                normalized.startsWith("zh") -> return CHINESE_SIMPLIFIED
                normalized.startsWith("ar-eg") || base == "arz" -> return ARABIC_EGYPT
                normalized.startsWith("ar-ma") || normalized.startsWith("ar-dz") || normalized.startsWith("ar-tn") || base == "ary" || base == "arq" || base == "aeb" -> return ARABIC_MAGHREBI
                normalized.startsWith("ar-lb") || normalized.startsWith("ar-sy") || base == "apc" -> return ARABIC_NORTH_LEVANTINE
                normalized.startsWith("ar-il") || normalized.startsWith("ar-jo") || base == "ajp" -> return ARABIC_SOUTH_LEVANTINE
                normalized.startsWith("ar-iq") || base == "acm" -> return ARABIC_MESOPOTAMIAN
                normalized.startsWith("ar-sd") || base == "apd" -> return ARABIC_SUDANESE
                base == "iw" || base == "he" -> return HEBREW
                base == "in" || base == "id" -> return INDONESIAN
                base == "fil" || base == "tl" -> return FILIPINO
                base == "nb" || base == "nn" || base == "no" -> return NORWEGIAN
            }

            return entries.firstOrNull {
                it.code.isNotBlank() && it.code.equals(base, ignoreCase = true)
            } ?: SYSTEM
        }
    }
}

@Serializable
enum class VelocityUnit(val symbol: String) {
    FEET_PER_SECOND("fps"),
    METERS_PER_SECOND("m/s");

    companion object {
        fun fromValue(value: String): VelocityUnit {
            val normalized = value.trim().uppercase()
            return when {
                normalized.contains("M/S") || normalized.contains("MPS") || normalized.contains("MET") -> METERS_PER_SECOND
                else -> FEET_PER_SECOND
            }
        }
    }
}

@Serializable
data class UnitPreferences(
    val scaleUnit: MeasurementUnit = MeasurementUnit.INCHES,
    val distanceUnit: DistanceUnit = DistanceUnit.YARDS,
    val turretIncrement: TurretIncrement = TurretIncrement.MOA_QUARTER,
    val velocityUnit: VelocityUnit = VelocityUnit.FEET_PER_SECOND,
    val bulletWeightUnit: BulletWeightUnit = BulletWeightUnit.GRAINS,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.FAHRENHEIT,
    val pressureUnit: PressureUnit = PressureUnit.INCHES_OF_MERCURY,
    val altitudeUnit: AltitudeUnit = AltitudeUnit.FEET,
    val windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    val energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS,
    val bulletDimensionUnit: BulletDimensionUnit = BulletDimensionUnit.INCHES,
    val windReference: WindReferenceMode = WindReferenceMode.DIRECTION_OF_FIRE,
    val targetDesignation: TargetDesignationMode = TargetDesignationMode.ALPHA,
    val holdIndicatorStyle: HoldIndicatorStyle = HoldIndicatorStyle.ARROWS,
    val holdPrecision: HoldPrecision = HoldPrecision.PRECISE
) {
    val isMetricDistance: Boolean get() = distanceUnit == DistanceUnit.METERS
    val isMetricScale: Boolean get() = scaleUnit == MeasurementUnit.CENTIMETERS
    val isMilTurret: Boolean get() = turretIncrement.isMil
    val isMetricVelocity: Boolean get() = velocityUnit == VelocityUnit.METERS_PER_SECOND

    val systemPreset: MeasurementUnitSystem
        get() = if (isMetricDistance || isMetricScale) {
            MeasurementUnitSystem.METRIC
        } else {
            MeasurementUnitSystem.IMPERIAL
        }

    companion object {
        val IMPERIAL = UnitPreferences(
            scaleUnit = MeasurementUnit.INCHES,
            distanceUnit = DistanceUnit.YARDS,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            velocityUnit = VelocityUnit.FEET_PER_SECOND,
            bulletWeightUnit = BulletWeightUnit.GRAINS,
            temperatureUnit = TemperatureUnit.FAHRENHEIT,
            pressureUnit = PressureUnit.INCHES_OF_MERCURY,
            altitudeUnit = AltitudeUnit.FEET,
            windSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
            energyUnit = EnergyUnit.FOOT_POUNDS,
            bulletDimensionUnit = BulletDimensionUnit.INCHES,
            windReference = WindReferenceMode.DIRECTION_OF_FIRE,
            targetDesignation = TargetDesignationMode.ALPHA,
            holdIndicatorStyle = HoldIndicatorStyle.ARROWS,
            holdPrecision = HoldPrecision.PRECISE
        )

        val METRIC = UnitPreferences(
            scaleUnit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            turretIncrement = TurretIncrement.MIL_TENTH,
            velocityUnit = VelocityUnit.METERS_PER_SECOND,
            bulletWeightUnit = BulletWeightUnit.GRAMS,
            temperatureUnit = TemperatureUnit.CELSIUS,
            pressureUnit = PressureUnit.HECTOPASCALS,
            altitudeUnit = AltitudeUnit.METERS,
            windSpeedUnit = WindSpeedUnit.METERS_PER_SECOND,
            energyUnit = EnergyUnit.JOULES,
            bulletDimensionUnit = BulletDimensionUnit.MILLIMETERS,
            windReference = WindReferenceMode.DIRECTION_OF_FIRE,
            targetDesignation = TargetDesignationMode.ALPHA,
            holdIndicatorStyle = HoldIndicatorStyle.ARROWS,
            holdPrecision = HoldPrecision.PRECISE
        )
    }
}

@Serializable
enum class MeasurementUnitSystem {
    IMPERIAL,
    METRIC
}

val MeasurementUnitSystem.isMetric: Boolean
    get() = this == MeasurementUnitSystem.METRIC

val MeasurementUnitSystem.distanceUnitSymbol: String
    get() = if (isMetric) "m" else "yd"

val MeasurementUnitSystem.deviationUnitSymbol: String
    get() = if (isMetric) "cm" else "in"

val MeasurementUnitSystem.velocityUnitSymbol: String
    get() = if (isMetric) "m/s" else "fps"

val MeasurementUnitSystem.defaultScaleUnit: MeasurementUnit
    get() = if (isMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES

val MeasurementUnitSystem.defaultDistanceUnit: DistanceUnit
    get() = if (isMetric) DistanceUnit.METERS else DistanceUnit.YARDS

val MeasurementUnitSystem.defaultTurretIncrement: TurretIncrement
    get() = if (isMetric) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER

val MeasurementUnitSystem.defaultVelocityUnit: VelocityUnit
    get() = if (isMetric) VelocityUnit.METERS_PER_SECOND else VelocityUnit.FEET_PER_SECOND

val MeasurementUnit.unitSystem: MeasurementUnitSystem
    get() = if (this == MeasurementUnit.CENTIMETERS) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL

val DistanceUnit.unitSystem: MeasurementUnitSystem
    get() = if (this == DistanceUnit.METERS) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL

val VelocityUnit.unitSystem: MeasurementUnitSystem
    get() = if (this == VelocityUnit.METERS_PER_SECOND) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL


@Serializable
enum class TopBarAction(val id: String) {
    PHOTO_DROPDOWN("photo"),
    BALLISTIC_TABLE("ballistic_table"),
    GRID_TOGGLE("grid"),
    GROUP_ROW_TOGGLE("group_row"),
    FAVORITES("favorites"),
    SHOT_TIMER("shot_timer")
}

@Serializable
enum class AppStartScreen {
    TARGET_ANALYSIS,
    BALLISTIC_TABLE,
    SHOT_TIMER,
    HIT_FACTOR,
    SNIPER_MODE,
    MATCH_MANAGEMENT,
    FAVORITES
}

@Serializable
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val nightVisionColor: NightVisionColor = NightVisionColor.RED,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val keepScreenOn: Boolean = false,
    val startScreen: AppStartScreen = AppStartScreen.TARGET_ANALYSIS,
    val unitSystem: MeasurementUnitSystem = MeasurementUnitSystem.IMPERIAL,
    val scaleUnit: MeasurementUnit = MeasurementUnit.INCHES,
    val distanceUnit: DistanceUnit = DistanceUnit.YARDS,
    val turretIncrement: TurretIncrement = TurretIncrement.MOA_QUARTER,
    val velocityUnit: VelocityUnit = VelocityUnit.FEET_PER_SECOND,
    val bulletWeightUnit: BulletWeightUnit = BulletWeightUnit.GRAINS,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.FAHRENHEIT,
    val pressureUnit: PressureUnit = PressureUnit.INCHES_OF_MERCURY,
    val altitudeUnit: AltitudeUnit = AltitudeUnit.FEET,
    val windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    val energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS,
    val bulletDimensionUnit: BulletDimensionUnit = BulletDimensionUnit.INCHES,
    val windReference: WindReferenceMode = WindReferenceMode.DIRECTION_OF_FIRE,
    val targetDesignation: TargetDesignationMode = TargetDesignationMode.ALPHA,
    val holdIndicatorStyle: HoldIndicatorStyle = HoldIndicatorStyle.ARROWS,
    val holdPrecision: HoldPrecision = HoldPrecision.PRECISE,
    val hideInlineMetricButtons: Boolean = true,
    val visibleTopBarActions: List<TopBarAction> = listOf(
        TopBarAction.PHOTO_DROPDOWN,
        TopBarAction.BALLISTIC_TABLE,
        TopBarAction.GRID_TOGGLE
    ),
    val calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.CALIPER_ARROW,
    val calibrationDotColor: DotColorPreset = DotColorPreset.ELECTRIC_BLUE,
    val aimDotStyle: AimDotStyle = AimDotStyle.SCOPE_DIAMOND,
    val aimDotColor: DotColorPreset = DotColorPreset.AMBER_GOLD,
    val shotDotStyle: ShotDotStyle = ShotDotStyle.RING_WITH_DOT,
    val shotDotColor: DotColorPreset = DotColorPreset.NEON_GREEN,
    val moaDotStyle: MoaDotStyle = MoaDotStyle.MPI_CROSSHAIR_RING,
    val moaDotColor: DotColorPreset = DotColorPreset.CRIMSON_RED,
    val showImpactNumbersOnCanvas: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val autoMagnifierEnabled: Boolean = true,
    val defaultTimerSensitivity: Float = 0.80f,
    val defaultEchoLockoutMs: Int = 100,
    val defaultStartDelayMode: StartDelayMode = StartDelayMode.RANDOM_1_3S,
    val defaultParTimeMillis: Long? = null,
    val highVisRangeHudEnabled: Boolean = false
) {
    val unitPreferences: UnitPreferences
        get() = UnitPreferences(
            scaleUnit = scaleUnit,
            distanceUnit = distanceUnit,
            turretIncrement = turretIncrement,
            velocityUnit = velocityUnit,
            bulletWeightUnit = bulletWeightUnit,
            temperatureUnit = temperatureUnit,
            pressureUnit = pressureUnit,
            altitudeUnit = altitudeUnit,
            windSpeedUnit = windSpeedUnit,
            energyUnit = energyUnit,
            bulletDimensionUnit = bulletDimensionUnit,
            windReference = windReference,
            targetDesignation = targetDesignation,
            holdIndicatorStyle = holdIndicatorStyle,
            holdPrecision = holdPrecision
        )
}

