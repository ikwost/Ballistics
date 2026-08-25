package com.eli.testai.ui.target.components.canvas

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.eli.testai.core.model.AimDotStyle
import com.eli.testai.core.model.CalibrationDotStyle
import com.eli.testai.core.model.MoaDotStyle
import com.eli.testai.core.model.ShotDotStyle

/**
 * Immutable bundle of canvas dot rendering styles and colors to optimize Jetpack Compose skipping.
 */
@Immutable
data class TargetCanvasStyling(
    val calibrationDotStyle: CalibrationDotStyle = CalibrationDotStyle.PRECISION_RETICLE,
    val calibrationDotColor: Color? = null,
    val aimDotStyle: AimDotStyle = AimDotStyle.SCOPE_DIAMOND,
    val aimDotColor: Color? = null,
    val shotDotStyle: ShotDotStyle = ShotDotStyle.RING_WITH_DOT,
    val shotDotColor: Color? = null,
    val moaDotStyle: MoaDotStyle = MoaDotStyle.MPI_CROSSHAIR_RING,
    val moaDotColor: Color? = null,
    val showImpactNumbersOnCanvas: Boolean = true
)
