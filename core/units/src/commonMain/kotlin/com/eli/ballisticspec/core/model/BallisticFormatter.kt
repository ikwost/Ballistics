package com.eli.ballisticspec.core.model

import kotlin.math.abs
import kotlin.math.round

object BallisticFormatter {

    fun formatElevation(
        elevationMil: Float,
        style: HoldIndicatorStyle,
        precision: HoldPrecision,
        clickSizeMil: Float = 0.1f
    ): String {
        val rounded = resolveHoldValue(elevationMil, precision, clickSizeMil)
        val formatted = formatHoldMagnitude(rounded, precision, clickSizeMil)

        return when (style) {
            HoldIndicatorStyle.ARROWS -> if (rounded >= 0f) "▲ $formatted" else "▼ $formatted"
            HoldIndicatorStyle.LETTERS -> if (rounded >= 0f) "$formatted U" else "$formatted D"
            HoldIndicatorStyle.PLUS_MINUS -> if (rounded >= 0f) "+$formatted" else "-$formatted"
        }
    }

    fun formatWindage(
        windageMil: Float,
        style: HoldIndicatorStyle,
        precision: HoldPrecision,
        clickSizeMil: Float = 0.1f
    ): String {
        val rounded = resolveHoldValue(windageMil, precision, clickSizeMil)
        val formatted = formatHoldMagnitude(rounded, precision, clickSizeMil)

        return when (style) {
            HoldIndicatorStyle.ARROWS -> if (rounded >= 0f) "◄ $formatted" else "► $formatted"
            HoldIndicatorStyle.LETTERS -> if (rounded >= 0f) "$formatted L" else "$formatted R"
            HoldIndicatorStyle.PLUS_MINUS -> if (rounded >= 0f) "+$formatted" else "-$formatted"
        }
    }

    private fun resolveHoldValue(
        value: Float,
        precision: HoldPrecision,
        clickSizeMil: Float
    ): Float {
        require(value.isFinite()) { "Hold must be finite" }
        return if (precision == HoldPrecision.ROUNDED) {
            quantizeHold(value, clickSizeMil)
        } else {
            value
        }
    }

    private fun formatHoldMagnitude(
        rounded: Float,
        precision: HoldPrecision,
        clickSizeMil: Float
    ): String {
        val decimals = if (precision == HoldPrecision.ROUNDED) {
            decimalPlaces(clickSizeMil)
        } else {
            2
        }
        return formatUnsignedFixedUs(abs(rounded), decimals)
    }

    private fun quantizeHold(value: Float, step: Float): Float {
        require(step.isFinite() && step > 0f) { "Used click step must be finite and positive" }
        val clicks = value / step
        require(clicks.isFinite()) { "Click quantization overflow" }
        val rounded = round(clicks) * step
        require(rounded.isFinite()) { "Rounded hold overflow" }
        return rounded
    }

    private fun decimalPlaces(step: Float): Int {
        require(step.isFinite() && step > 0f) { "Used click step must be finite and positive" }
        val raw = step.toString()
        val expIndex = raw.indexOfAny(charArrayOf('e', 'E'))
        val mantissa = if (expIndex >= 0) raw.substring(0, expIndex) else raw
        val exponent = if (expIndex >= 0) raw.substring(expIndex + 1).toInt() else 0
        val dotIndex = mantissa.indexOf('.')
        val intPart = if (dotIndex >= 0) mantissa.substring(0, dotIndex) else mantissa
        val trimmedFraction = if (dotIndex >= 0) {
            mantissa.substring(dotIndex + 1).trimEnd('0')
        } else {
            ""
        }
        val scale = if (trimmedFraction.isNotEmpty()) {
            trimmedFraction.length - exponent
        } else {
            val trailingIntZeros = intPart.length - intPart.trimEnd('0').length
            -trailingIntZeros - exponent
        }
        return scale.coerceAtLeast(0)
    }

    private fun formatUnsignedFixedUs(magnitude: Float, decimals: Int): String {
        require(magnitude.isFinite() && magnitude >= 0f) {
            "Hold magnitude must be finite and non-negative"
        }
        val places = decimals.coerceAtLeast(0)
        if (magnitude == 0f) {
            return zeroFixed(places)
        }

        val raw = magnitude.toDouble().toString()
        val expIndex = raw.indexOfAny(charArrayOf('e', 'E'))
        val mantissa = if (expIndex >= 0) raw.substring(0, expIndex) else raw
        val exponent = if (expIndex >= 0) raw.substring(expIndex + 1).toInt() else 0
        val dotIndex = mantissa.indexOf('.')
        val intPart = if (dotIndex >= 0) mantissa.substring(0, dotIndex) else mantissa
        val fracPart = if (dotIndex >= 0) mantissa.substring(dotIndex + 1) else ""
        val allDigits = intPart + fracPart
        val firstNonZero = allDigits.indexOfFirst { it != '0' }
        if (firstNonZero < 0) {
            return zeroFixed(places)
        }

        val digits = allDigits.substring(firstNonZero)
        val pointIndex = intPart.length + exponent - firstNonZero
        val keepCount = pointIndex + places

        if (keepCount < 0) {
            return zeroFixed(places)
        }
        if (keepCount == 0) {
            return if (digits[0] >= '5') {
                if (places == 0) "1" else "0." + "0".repeat(places - 1) + "1"
            } else {
                zeroFixed(places)
            }
        }

        val kept = CharArray(keepCount) { index ->
            if (index < digits.length) digits[index] else '0'
        }
        var carry = keepCount < digits.length && digits[keepCount] >= '5'
        var index = keepCount - 1
        while (carry && index >= 0) {
            if (kept[index] < '9') {
                kept[index] = (kept[index].code + 1).toChar()
                carry = false
            } else {
                kept[index] = '0'
                index--
            }
        }

        val finalDigits = if (carry) "1" + kept.concatToString() else kept.concatToString()
        val finalPointIndex = if (carry) pointIndex + 1 else pointIndex

        if (places == 0) {
            return finalDigits
        }
        return if (finalPointIndex <= 0) {
            "0." + "0".repeat(-finalPointIndex) + finalDigits
        } else {
            finalDigits.substring(0, finalPointIndex) + "." + finalDigits.substring(finalPointIndex)
        }
    }

    private fun zeroFixed(decimals: Int): String =
        if (decimals == 0) "0" else "0." + "0".repeat(decimals)
}
