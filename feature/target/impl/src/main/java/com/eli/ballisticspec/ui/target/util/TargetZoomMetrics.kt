package com.eli.ballisticspec.ui.target.util

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Encapsulates zoom-responsive geometric, typographic, and stroke scaling metrics
 * for the target canvas.
 *
 * When the canvas is magnified via `graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)`,
 * this utility calculates the inverse scaling factors required to keep reticles,
 * dots, badges, lines, and hit-targets sharp, precise, and unobtrusive on screen.
 */
@Immutable
data class TargetZoomMetrics(
    val zoomScale: Float
) {
    /**
     * Adaptive scale factor for annotation dots (calibration, aim points, shot markers, MPI).
     *
     * Uses proportional growth (Natural Reticle Model):
     * As the canvas magnifies by `zoomScale`, the dot in canvas coordinates scales by `1.0f / sqrt(zoomScale)`.
     * On the physical screen, the dot grows gently proportional to `sqrt(zoomScale)` so it matches
     * enlarged target features (ruler tick marks, bullet holes) without becoming oversized.
     *
     * - At 1.0x: 1.00f (100% base size on screen)
     * - At 2.0x: ~0.71f in canvas (results in ~1.41x on screen)
     * - At 3.0x: ~0.58f in canvas (results in ~1.73x on screen)
     * - At 5.0x: ~0.45f in canvas (results in ~2.24x on screen)
     */
    val dotScale: Float = if (zoomScale > 1.0f) {
        (1.0f / kotlin.math.sqrt(zoomScale.toDouble()).toFloat())
    } else {
        1.0f
    }

    /**
     * Inverse scale for grid lines and dashed baseline dividers so they remain razor-sharp (~1px).
     */
    val strokeScale: Float = if (zoomScale > 1.0f) {
        (1.0f / zoomScale).coerceAtLeast(0.1f)
    } else {
        1.0f
    }

    /**
     * Touch hit-test radius in canvas coordinates to maintain a consistent ~72px screen tap target.
     */
    val handleHitRadius: Float = (72f / zoomScale.coerceAtLeast(1.0f)).coerceAtLeast(32f)

    /**
     * Helper to compute safe stroke width that never disappears below minimum visible threshold.
     */
    fun strokeWidth(baseWidth: Float, minWidth: Float = 0.8f): Float {
        return (baseWidth * dotScale).coerceAtLeast(minWidth)
    }

    /**
     * Calculates the exact canvas font size required to maintain a constant screen SP size.
     * Default follows Material Design 3 Label Small token (11sp).
     *
     * When multiplied by `zoomScale` in graphicsLayer, the resulting screen font size equals `targetScreenSp`.
     */
    fun badgeFontSize(targetScreenSp: Float = 11f): TextUnit {
        return (targetScreenSp / zoomScale.coerceAtLeast(1.0f)).sp
    }

    /**
     * Converts a target physical screen pixel distance to its canvas coordinate equivalent.
     */
    fun screenPxToCanvas(screenPx: Float): Float {
        return screenPx / zoomScale.coerceAtLeast(1.0f)
    }

    companion object {
        val Unscaled = TargetZoomMetrics(zoomScale = 1.0f)

        fun of(zoomScale: Float): TargetZoomMetrics {
            return if (zoomScale <= 1.0f) Unscaled else TargetZoomMetrics(zoomScale)
        }
    }
}
