package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.runtime.Immutable
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.ShotDotStyle

/**
 * Immutable pure-Kotlin bundle of canvas dot rendering styles and color hexes (Zero Compose UI dependencies).
 */
@Immutable
data class TargetCanvasStyling(
    val calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.PRECISION_RETICULE,
    val calibrationDotColorHex: Long? = null,
    val aimDotStyle: AimDotStyle = AimDotStyle.SCOPE_DIAMOND,
    val aimDotColorHex: Long? = null,
    val shotDotStyle: ShotDotStyle = ShotDotStyle.RING_WITH_DOT,
    val shotDotColorHex: Long? = null,
    val moaDotStyle: MoaDotStyle = MoaDotStyle.MPI_CROSSHAIR_RING,
    val moaDotColorHex: Long? = null,
    val showImpactNumbersOnCanvas: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val autoMagnifierEnabled: Boolean = true
)
