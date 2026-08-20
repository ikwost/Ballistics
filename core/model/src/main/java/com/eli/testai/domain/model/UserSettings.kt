package com.eli.testai.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Serializable
enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val flagEmoji: String
) {
    SYSTEM("", "System Default", "System Default", "🌐"),
    ENGLISH("en", "English", "English", "🇺🇸"),
    UKRAINIAN("uk", "Ukrainian", "Українська", "🇺🇦"),
    GERMAN("de", "German", "Deutsch", "🇩🇪"),
    FRENCH("fr", "French", "Français", "🇫🇷"),
    SPANISH("es", "Spanish", "Español", "🇪🇸"),
    ITALIAN("it", "Italian", "Italiano", "🇮🇹"),
    POLISH("pl", "Polish", "Polski", "🇵🇱"),
    PORTUGUESE("pt", "Portuguese", "Português", "🇵🇹"),
    TURKISH("tr", "Turkish", "Türkçe", "🇹🇷")
}

@Serializable
enum class MeasurementUnitSystem(val displayName: String) {
    IMPERIAL("Imperial (Inches, Yards, MOA)"),
    METRIC("Metric (Centimeters, Meters, MIL)")
}

@Serializable
enum class TopBarAction(val id: String, val title: String) {
    PHOTO_DROPDOWN("photo", "Target Photo Actions"),
    BALLISTIC_TABLE("ballistic_table", "Ballistic Trajectory Table"),
    GRID_TOGGLE("grid", "Grid Overlay Toggle"),
    GROUP_ROW_TOGGLE("group_row", "Shot Group Bar Toggle"),
    FAVORITES("favorites", "Favorites Profiles")
}

@Serializable
enum class ImpactMarkerStyle(val displayName: String) {
    RING_WITH_DOT("Ring with Center Dot"),
    CROSSHAIR("Tactical Crosshair"),
    SOLID_BULLET_HOLE("Solid Bullet Hole")
}

@Serializable
enum class ImpactMarkerColor(val displayName: String, val hex: Long) {
    NEON_GREEN("Neon Green", 0xFF00FF66),
    ELECTRIC_BLUE("Electric Blue", 0xFF00E5FF),
    AMBER_GOLD("Amber Gold", 0xFFFFB300),
    CRIMSON_RED("Crimson Red", 0xFFFF1744),
    HOT_PINK("Hot Pink", 0xFFFF4081),
    BRIGHT_WHITE("Bright White", 0xFFFFFFFF),
    SIGNAL_YELLOW("Signal Yellow", 0xFFFFEA00)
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
