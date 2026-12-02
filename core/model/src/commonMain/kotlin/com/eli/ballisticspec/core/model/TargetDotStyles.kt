package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CalibrationDotStyle {
    CALIPER_ARROW,
    PRECISION_RETICULE,
    MINIMALIST_PIN,
    CORNER_BRACKETS,
    DIAMOND_CROSSHAIR,
    BULLSEYE_RING,
    OCTAGON_GRID,
    CROSS_HAIR_BOX
}

@Serializable
enum class AimDotStyle {
    SCOPE_DIAMOND,
    MIL_DOT_CROSSHAIR,
    TACTICAL_CHEVRON,
    OPEN_CIRCLE,
    REFLEX_DOT,
    HOLO_RING_CROSS,
    DUAL_CHEVRON
}

@Serializable
enum class ShotDotStyle {
    RING_WITH_DOT,
    TACTICAL_CROSSHAIR,
    SOLID_BULLET_HOLE,
    TRIANGLE_POINTER,
    NUMBERED_BADGE,
    DIAMOND_BADGE,
    HEXAGON_MARKER
}

@Serializable
enum class MoaDotStyle {
    MPI_CROSSHAIR_RING,
    TARGET_BULLSEYE,
    CONCENTRIC_CIRCLES,
    TACTICAL_DIAMOND,
    STAR_RETICULE,
    QUAD_TICK_CIRCLE,
    DELTA_CENTER
}

@Serializable
enum class DotColorPreset(val hex: Long) {
    NEON_GREEN(0xFF00FF66),
    ELECTRIC_BLUE(0xFF00E5FF),
    AMBER_GOLD(0xFFFFB300),
    CRIMSON_RED(0xFFFF1744),
    HOT_PINK(0xFFFF4081),
    BRIGHT_WHITE(0xFFFFFFFF),
    SIGNAL_YELLOW(0xFFFFEA00),
    TANGERINE_ORANGE(0xFFFF6D00)
}
