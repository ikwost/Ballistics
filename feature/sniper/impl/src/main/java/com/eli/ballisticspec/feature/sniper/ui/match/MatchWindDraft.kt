package com.eli.ballisticspec.feature.sniper.ui.match

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import java.util.Locale

/** Local dialog draft; accepted storage values are never reconstructed from rounded presentation. */
internal class MatchWindDraft(initialUnit: WindSpeedUnit) {
    internal data class Snapshot(
        val rawText: String,
        val representedUnit: WindSpeedUnit,
        val canonicalMps: Float?,
        val valid: Boolean
    )
    internal data class Token(val owner: Any, val unit: WindSpeedUnit, val generation: Long)
    private val owner = Any()
    private var generation = 0L
    private var active = true
    var snapshot by mutableStateOf(Snapshot("", initialUnit, null, true))
        private set

    fun token() = Token(owner, snapshot.representedUnit, generation)
    private fun owns(token: Token) = active && token.owner === owner &&
        token.unit == snapshot.representedUnit && token.generation == generation

    fun represent(unit: WindSpeedUnit) {
        if (!active || unit == snapshot.representedUnit) return
        generation++
        val current = snapshot
        snapshot = current.copy(
            representedUnit = unit,
            rawText = if (current.valid && current.canonicalMps != null)
                formatMatchWind(current.canonicalMps, unit) else current.rawText
        )
    }

    fun edit(raw: String, token: Token) {
        if (!owns(token) || raw == snapshot.rawText) return
        if (raw.isBlank()) {
            snapshot = snapshot.copy(rawText = raw, canonicalMps = null, valid = true)
            return
        }
        val parsed = raw.toDoubleOrNull()
        // Constants are promoted before arithmetic. Strict inclusive canonical 0..50,
        // with no epsilon or Float rounding accommodation at either endpoint.
        val canonical = parsed?.let { value ->
            when (snapshot.representedUnit) {
                WindSpeedUnit.METERS_PER_SECOND -> value
                WindSpeedUnit.MILES_PER_HOUR -> value * UnitConverterUtil.MPS_PER_MPH.toDouble()
                WindSpeedUnit.KNOTS -> value * UnitConverterUtil.MPH_PER_KNOT.toDouble() * UnitConverterUtil.MPS_PER_MPH.toDouble()
                WindSpeedUnit.KILOMETERS_PER_HOUR -> value * UnitConverterUtil.MPH_PER_KMH.toDouble() * UnitConverterUtil.MPS_PER_MPH.toDouble()
            }
        }
        // Double parsing can underflow a negative nonzero decimal to -0.0.
        val decimal = raw.toBigDecimalOrNull()
        val negative = decimal?.signum() == -1
        val valid = decimal != null && parsed != null && parsed.isFinite() && !negative &&
            canonical != null && canonical.isFinite() && canonical in 0.0..50.0
        snapshot = snapshot.copy(rawText = raw, canonicalMps = if (valid) canonical!!.toFloat() else null, valid = valid)
    }

    fun confirm(token: Token, onAccepted: (Float?) -> Unit): Boolean {
        if (!owns(token) || !snapshot.valid) return false
        val canonical = snapshot.canonicalMps
        invalidate()
        onAccepted(canonical)
        return true
    }

    fun invalidate() { active = false; generation++ }
}

internal fun formatMatchWind(mps: Float, unit: WindSpeedUnit): String {
    val display = when (unit) {
        WindSpeedUnit.METERS_PER_SECOND -> mps
        WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.mpsToMph(mps)
        WindSpeedUnit.KNOTS -> UnitConverterUtil.mphToKnots(UnitConverterUtil.mpsToMph(mps))
        WindSpeedUnit.KILOMETERS_PER_HOUR -> UnitConverterUtil.mphToKmh(UnitConverterUtil.mpsToMph(mps))
    }
    return String.format(Locale.US, "%.1f", display)
}
