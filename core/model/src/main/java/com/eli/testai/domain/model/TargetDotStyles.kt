package com.eli.testai.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class CalibrationDotStyle(val displayName: String) {
    PRECISION_RETICLE("Precision Reticle"),
    MINIMALIST_PIN("Minimalist Pin"),
    CORNER_BRACKETS("Corner Brackets"),
    DIAMOND_CROSSHAIR("Diamond Crosshair"),
    BULLSEYE_RING("Bullseye Ring"),
    OCTAGON_GRID("Octagon Grid"),
    CROSS_HAIR_BOX("Crosshair Box")
}

@Serializable
enum class AimDotStyle(val displayName: String) {
    SCOPE_DIAMOND("Scope Diamond"),
    MIL_DOT_CROSSHAIR("Mil-Dot Crosshair"),
    TACTICAL_CHEVRON("Tactical Chevron"),
    OPEN_CIRCLE("Open Circle"),
    REFLEX_DOT("Reflex Red Dot"),
    HOLO_RING_CROSS("Holographic Ring"),
    DUAL_CHEVRON("Dual Chevron")
}

@Serializable
enum class ShotDotStyle(val displayName: String) {
    RING_WITH_DOT("Ring with Dot"),
    TACTICAL_CROSSHAIR("Tactical Crosshair"),
    SOLID_BULLET_HOLE("Solid Bullet Hole"),
    TRIANGLE_POINTER("Triangle Pointer"),
    NUMBERED_BADGE("Numbered Badge Box"),
    DIAMOND_BADGE("Diamond Badge"),
    HEXAGON_MARKER("Hexagon Marker")
}

@Serializable
enum class MoaDotStyle(val displayName: String) {
    MPI_CROSSHAIR_RING("MPI Crosshair Ring"),
    TARGET_BULLSEYE("Target Bullseye"),
    CONCENTRIC_CIRCLES("Concentric Circles"),
    TACTICAL_DIAMOND("Tactical Diamond"),
    STAR_RETICLE("Star Reticle"),
    QUAD_TICK_CIRCLE("Quad-Tick Circle"),
    DELTA_CENTER("Delta Center")
}

@Serializable
enum class DotColorPreset(val displayName: String, val hex: Long) {
    NEON_GREEN("Neon Green", 0xFF00FF66),
    ELECTRIC_BLUE("Electric Blue", 0xFF00E5FF),
    AMBER_GOLD("Amber Gold", 0xFFFFB300),
    CRIMSON_RED("Crimson Red", 0xFFFF1744),
    HOT_PINK("Hot Pink", 0xFFFF4081),
    BRIGHT_WHITE("Bright White", 0xFFFFFFFF),
    SIGNAL_YELLOW("Signal Yellow", 0xFFFFEA00),
    TANGERINE_ORANGE("Tangerine Orange", 0xFFFF6D00)
}
