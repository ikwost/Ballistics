package com.eli.ballisticspec.core.model

import java.math.BigDecimal
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

object BallisticFormatter {

    fun formatElevation(
        elevationMil: Float,
        style: HoldIndicatorStyle,
        precision: HoldPrecision,
        clickSizeMil: Float = 0.1f
    ): String {
        require(elevationMil.isFinite()) { "Hold must be finite" }
        val rounded = if (precision == HoldPrecision.ROUNDED) {
            quantizeHold(elevationMil, clickSizeMil)
        } else {
            elevationMil
        }
        val formatted = String.format(
            Locale.US,
            if (precision == HoldPrecision.ROUNDED) "%.${decimalPlaces(clickSizeMil)}f" else "%.2f",
            abs(rounded)
        )

        return when (style) {
            HoldIndicatorStyle.ARROWS -> if (rounded >= 0) "▲ $formatted" else "▼ $formatted"
            HoldIndicatorStyle.LETTERS -> if (rounded >= 0) "$formatted U" else "$formatted D"
            HoldIndicatorStyle.PLUS_MINUS -> if (rounded >= 0) "+$formatted" else "-$formatted"
        }
    }

    fun formatWindage(
        windageMil: Float,
        style: HoldIndicatorStyle,
        precision: HoldPrecision,
        clickSizeMil: Float = 0.1f
    ): String {
        require(windageMil.isFinite()) { "Hold must be finite" }
        val rounded = if (precision == HoldPrecision.ROUNDED) {
            quantizeHold(windageMil, clickSizeMil)
        } else {
            windageMil
        }
        val formatted = String.format(
            Locale.US,
            if (precision == HoldPrecision.ROUNDED) "%.${decimalPlaces(clickSizeMil)}f" else "%.2f",
            abs(rounded)
        )

        return when (style) {
            HoldIndicatorStyle.ARROWS -> if (rounded >= 0) "◄ $formatted" else "► $formatted"
            HoldIndicatorStyle.LETTERS -> if (rounded >= 0) "$formatted L" else "$formatted R"
            HoldIndicatorStyle.PLUS_MINUS -> if (rounded >= 0) "+$formatted" else "-$formatted"
        }
    }
    private fun quantizeHold(value: Float, step: Float): Float {
        require(step.isFinite() && step > 0f) { "Used click step must be finite and positive" }
        val clicks = value / step
        require(clicks.isFinite()) { "Click quantization overflow" }
        val rounded = round(clicks) * step
        require(rounded.isFinite()) { "Rounded hold overflow" }
        return rounded
    }

    private fun decimalPlaces(step: Float): Int =
        BigDecimal(step.toString()).stripTrailingZeros().scale().coerceAtLeast(0)
}
