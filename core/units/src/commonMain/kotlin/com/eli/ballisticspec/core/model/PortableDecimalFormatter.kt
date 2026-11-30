package com.eli.ballisticspec.core.model

import kotlin.math.abs

object PortableDecimalFormatter {
    /** Formats a finite value with a decimal point and half-up display rounding. */
    fun formatFixedUs(value: Double, decimals: Int): String {
        require(value.isFinite()) { "Value must be finite" }
        val scale = decimals.coerceAtLeast(0)
        val parts = splitDecimal(abs(value).toString())
        val cut = parts.decimalPoint.toLong() + scale
        require(scale < Int.MAX_VALUE && cut < Int.MAX_VALUE) { "Formatted decimal is too long" }

        val digits = parts.digits
        val kept = when {
            cut <= 0 -> "0"
            cut >= digits.length -> digits.padEnd(cut.toInt(), '0')
            else -> digits.substring(0, cut.toInt())
        }
        val rounded = if (cut >= 0 && cut < digits.length && digits[cut.toInt()] >= '5') {
            incrementDigits(kept)
        } else {
            kept
        }
        val magnitude = rounded.trimStart('0').ifEmpty { "0" }
        val fixed = if (scale == 0) {
            magnitude
        } else {
            val padded = magnitude.padStart(scale + 1, '0')
            val point = padded.length - scale
            padded.substring(0, point) + "." + padded.substring(point)
        }
        return if (value < 0 && magnitude != "0") "-$fixed" else fixed
    }

    fun decimalPlacesForStep(step: Float): Int {
        require(step.isFinite() && step > 0f) { "Step must be finite and positive" }
        val parts = splitDecimal(step.toString())
        return (parts.digits.trimEnd('0').length - parts.decimalPoint).coerceAtLeast(0)
    }

    private fun splitDecimal(text: String): DecimalParts {
        val exponentStart = text.indexOf('E', ignoreCase = true)
        val significand = if (exponentStart < 0) text else text.substring(0, exponentStart)
        val exponent = if (exponentStart < 0) 0 else text.substring(exponentStart + 1).toInt()
        val point = significand.indexOf('.')
        if (point < 0) return DecimalParts(significand, significand.length + exponent)
        val digits = significand.removeRange(point, point + 1)
        return DecimalParts(digits, point + exponent)
    }

    private fun incrementDigits(digits: String): String {
        val rounded = digits.toCharArray()
        for (index in rounded.lastIndex downTo 0) {
            if (rounded[index] < '9') {
                rounded[index]++
                return rounded.concatToString()
            }
            rounded[index] = '0'
        }
        return "1" + rounded.concatToString()
    }

    private data class DecimalParts(val digits: String, val decimalPoint: Int)
}
