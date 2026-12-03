package com.eli.ballisticspec.feature.sniper.ui.match

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.domain.match.MatchWindDraftState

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
    private var draftState = MatchWindDraftState(representedUnit = initialUnit)
    var snapshot by mutableStateOf(draftState.toSnapshot())
        private set

    fun token() = Token(owner, snapshot.representedUnit, generation)
    private fun owns(token: Token) = active && token.owner === owner &&
        token.unit == snapshot.representedUnit && token.generation == generation

    fun represent(unit: WindSpeedUnit) {
        if (!active || unit == draftState.representedUnit) return
        val next = draftState.withRepresentedUnit(unit)
        if (next === draftState) return
        generation++
        draftState = next
        snapshot = next.toSnapshot()
    }

    fun edit(raw: String, token: Token) {
        if (!owns(token)) return
        val next = draftState.withRawText(raw)
        if (next === draftState) return
        draftState = next
        snapshot = next.toSnapshot()
    }

    fun confirm(token: Token, onAccepted: (Float?) -> Unit): Boolean {
        if (!owns(token) || !snapshot.valid) return false
        val canonical = snapshot.canonicalMps
        invalidate()
        onAccepted(canonical)
        return true
    }

    fun invalidate() { active = false; generation++ }

    private fun MatchWindDraftState.toSnapshot(): Snapshot = Snapshot(
        rawText = rawText,
        representedUnit = representedUnit,
        canonicalMps = canonicalMps,
        valid = valid
    )
}

internal fun formatMatchWind(mps: Float, unit: WindSpeedUnit): String =
    MatchWindDraftState.formatWindSpeed(mps, unit)
