package com.eli.ballisticspec.core.model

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
        val rounded = if (precision == HoldPrecision.ROUNDED) {
            round(elevationMil / clickSizeMil) * clickSizeMil
        } else {
            elevationMil
        }
        val formatted = String.format(
            Locale.US,
            if (precision == HoldPrecision.ROUNDED) "%.1f" else "%.2f",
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
        val rounded = if (precision == HoldPrecision.ROUNDED) {
            round(windageMil / clickSizeMil) * clickSizeMil
        } else {
            windageMil
        }
        val formatted = String.format(
            Locale.US,
            if (precision == HoldPrecision.ROUNDED) "%.1f" else "%.2f",
            abs(rounded)
        )

        return when (style) {
            HoldIndicatorStyle.ARROWS -> if (rounded >= 0) "◄ $formatted" else "► $formatted"
            HoldIndicatorStyle.LETTERS -> if (rounded >= 0) "$formatted L" else "$formatted R"
            HoldIndicatorStyle.PLUS_MINUS -> if (rounded >= 0) "+$formatted" else "-$formatted"
        }
    }
}
