package com.eli.testai.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Serializable
enum class AppLanguage(val code: String) {
    SYSTEM(""),
    ENGLISH("en"),
    UKRAINIAN("uk"),
    GERMAN("de"),
    FRENCH("fr"),
    SPANISH("es"),
    ITALIAN("it"),
    POLISH("pl"),
    PORTUGUESE("pt"),
    TURKISH("tr")
}

@Serializable
enum class MeasurementUnitSystem {
    IMPERIAL,
    METRIC
}

@Serializable
enum class TopBarAction(val id: String) {
    PHOTO_DROPDOWN("photo"),
    BALLISTIC_TABLE("ballistic_table"),
    GRID_TOGGLE("grid"),
    GROUP_ROW_TOGGLE("group_row"),
    FAVORITES("favorites")
}

@Serializable
enum class ImpactMarkerStyle {
    RING_WITH_DOT,
    CROSSHAIR,
    SOLID_BULLET_HOLE
}

@Serializable
enum class ImpactMarkerColor(val hex: Long) {
    NEON_GREEN(0xFF00FF66),
    ELECTRIC_BLUE(0xFF00E5FF),
    AMBER_GOLD(0xFFFFB300),
    CRIMSON_RED(0xFFFF1744),
    HOT_PINK(0xFFFF4081),
    BRIGHT_WHITE(0xFFFFFFFF),
    SIGNAL_YELLOW(0xFFFFEA00)
}

@Serializable
data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val unitSystem: MeasurementUnitSystem = MeasurementUnitSystem.IMPERIAL,
    val scaleUnit: MeasurementUnit = MeasurementUnit.INCHES,
    val distanceUnit: DistanceUnit = DistanceUnit.YARDS,
    val turretIncrement: TurretIncrement = TurretIncrement.MOA_QUARTER,
    val hideInlineMetricButtons: Boolean = true,
    val visibleTopBarActions: List<TopBarAction> = listOf(
        TopBarAction.PHOTO_DROPDOWN,
        TopBarAction.BALLISTIC_TABLE,
        TopBarAction.GRID_TOGGLE
    ),
    val calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.PRECISION_RETICLE,
    val calibrationDotColor: DotColorPreset = DotColorPreset.ELECTRIC_BLUE,
    val aimDotStyle: AimDotStyle = AimDotStyle.SCOPE_DIAMOND,
    val aimDotColor: DotColorPreset = DotColorPreset.AMBER_GOLD,
    val shotDotStyle: ShotDotStyle = ShotDotStyle.RING_WITH_DOT,
    val shotDotColor: DotColorPreset = DotColorPreset.NEON_GREEN,
    val moaDotStyle: MoaDotStyle = MoaDotStyle.MPI_CROSSHAIR_RING,
    val moaDotColor: DotColorPreset = DotColorPreset.CRIMSON_RED,
    val impactMarkerStyle: ImpactMarkerStyle = ImpactMarkerStyle.RING_WITH_DOT,
    val impactMarkerColor: ImpactMarkerColor = ImpactMarkerColor.NEON_GREEN,
    val showImpactNumbersOnCanvas: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val autoMagnifierEnabled: Boolean = true
)
