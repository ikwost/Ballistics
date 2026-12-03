package com.eli.ballisticspec.domain.match

import com.eli.ballisticspec.core.model.PortableDecimalFormatter
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.WindSpeedUnit

/**
 * Pure, immutable state machine for match entry wind-speed editing, unit conversion,
 * strict canonical `[0.0, 50.0]` m/s validation, and Locale.US display formatting.
 * Accepted canonical storage values are never reconstructed from rounded presentation text.
 */
data class MatchWindDraftState(
    val rawText: String = "",
    val representedUnit: WindSpeedUnit = WindSpeedUnit.METERS_PER_SECOND,
    val canonicalMps: Float? = null,
    val valid: Boolean = true
) {
    fun withRepresentedUnit(unit: WindSpeedUnit): MatchWindDraftState {
        if (unit == representedUnit) return this
        return copy(
            representedUnit = unit,
            rawText = if (valid && canonicalMps != null) {
                formatWindSpeed(canonicalMps, unit)
            } else {
                rawText
            }
        )
    }

    fun withRawText(raw: String): MatchWindDraftState {
        if (raw == rawText) return this
        if (raw.isBlank()) {
            return copy(rawText = raw, canonicalMps = null, valid = true)
        }
        val canonical = parseCanonicalWindMps(raw, representedUnit)
        return copy(
            rawText = raw,
            canonicalMps = canonical,
            valid = canonical != null
        )
    }

    companion object {
        const val MIN_CANONICAL_MPS = 0.0
        const val MAX_CANONICAL_MPS = 50.0

        fun formatWindSpeed(mps: Float, unit: WindSpeedUnit): String {
            val display = when (unit) {
                WindSpeedUnit.METERS_PER_SECOND -> mps
                WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.mpsToMph(mps)
                WindSpeedUnit.KNOTS -> UnitConverterUtil.mphToKnots(UnitConverterUtil.mpsToMph(mps))
                WindSpeedUnit.KILOMETERS_PER_HOUR -> UnitConverterUtil.mphToKmh(UnitConverterUtil.mpsToMph(mps))
            }
            return PortableDecimalFormatter.formatFixedUs(display.toDouble(), 1)
        }

        fun parseCanonicalWindMps(raw: String, unit: WindSpeedUnit): Float? {
            if (!isStrictNonNegativeDecimal(raw)) return null
            val parsed = raw.toDoubleOrNull() ?: return null
            if (!parsed.isFinite()) return null
            // Constants are promoted before arithmetic. Strict inclusive canonical 0..50,
            // with no epsilon or Float rounding accommodation at either endpoint.
            val canonical = when (unit) {
                WindSpeedUnit.METERS_PER_SECOND -> parsed
                WindSpeedUnit.MILES_PER_HOUR -> parsed * UnitConverterUtil.MPS_PER_MPH.toDouble()
                WindSpeedUnit.KNOTS ->
                    parsed * UnitConverterUtil.MPH_PER_KNOT.toDouble() * UnitConverterUtil.MPS_PER_MPH.toDouble()
                WindSpeedUnit.KILOMETERS_PER_HOUR ->
                    parsed * UnitConverterUtil.MPH_PER_KMH.toDouble() * UnitConverterUtil.MPS_PER_MPH.toDouble()
            }
            if (!canonical.isFinite() || canonical !in MIN_CANONICAL_MPS..MAX_CANONICAL_MPS) {
                return null
            }
            return canonical.toFloat()
        }

        /**
         * Matches BigDecimal(String) finite non-negative syntax without java.math.BigDecimal
         * so tiny negative decimals such as "-1e-999" or "-0.000000000000001" never underflow to +0.
         */
        internal fun isStrictNonNegativeDecimal(raw: String): Boolean {
            if (raw.isEmpty()) return false
            var index = 0
            var negative = false
            when (raw[index]) {
                '-' -> {
                    negative = true
                    index++
                }
                '+' -> index++
            }
            if (index >= raw.length) return false

            var hasDigit = false
            var hasNonZeroDigit = false
            var sawDot = false

            loop@ while (index < raw.length) {
                val ch = raw[index]
                when {
                    ch in '0'..'9' -> {
                        hasDigit = true
                        if (ch != '0') hasNonZeroDigit = true
                        index++
                    }
                    ch == '.' && !sawDot -> {
                        sawDot = true
                        index++
                    }
                    ch == 'e' || ch == 'E' -> break@loop
                    else -> return false
                }
            }

            if (!hasDigit) return false

            if (index < raw.length) {
                // Consume exponent indicator
                index++
                if (index >= raw.length) return false
                val expStart = index
                if (raw[index] == '+' || raw[index] == '-') {
                    index++
                    if (index >= raw.length) return false
                }
                val expDigitsStart = index
                while (index < raw.length) {
                    if (raw[index] !in '0'..'9') return false
                    index++
                }
                if (expDigitsStart == index) return false
                if (raw.substring(expStart, index).toIntOrNull() == null) return false
            }

            return !(negative && hasNonZeroDigit)
        }
    }
}
