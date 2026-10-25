package com.eli.ballisticspec.ui.favorites.util

import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import com.eli.ballisticspec.ui.favorites.AddEditProfileUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Presentation only: persisted form state and all physical consumers remain in grains. */
class ProfileBulletWeightEditor(
    private val source: StateFlow<AddEditProfileUiState>,
    settings: Flow<UserSettings>,
    scope: CoroutineScope,
    private val commit: (String) -> Unit
) {
    data class State(val text: String, val unit: BulletWeightUnit, val generation: Long = 0L)
    private var canonical = source.value.bulletGrain
    private var unit = BulletWeightUnit.GRAINS
    private var generation = 0L
    private val mutable = MutableStateFlow(State(canonical, unit, generation))
    val state: StateFlow<State> = mutable.asStateFlow()

    init {
        scope.launch {
            combine(source.map { it.bulletGrain }.distinctUntilChanged(),
                settings.map { it.bulletWeightUnit }.distinctUntilChanged()) { mass, preference -> mass to preference }
                .collect { (mass, preference) ->
                    // A queued older source emission must never replace a newer synchronous edit.
                    if (mass == source.value.bulletGrain && (mass != canonical || preference != unit)) {
                        canonical = mass
                        unit = preference
                        generation++
                        mutable.value = State(display(canonical, unit), unit, generation)
                    }
                }
        }
    }

    fun edit(raw: String, representedUnit: BulletWeightUnit, generation: Long) {
        val displayed = mutable.value
        if (representedUnit != displayed.unit || generation != displayed.generation || raw == displayed.text) return
        val text = if (unit == BulletWeightUnit.GRAINS) UnitConverterUtil.filterDecimal(raw, maxDecimals = 1) else raw
        val converted = if (unit == BulletWeightUnit.GRAINS || text.isBlank()) text else {
            val value = text.toDoubleOrNull()
            if (value == null || !value.isFinite()) text else {
                BigDecimal.valueOf(value).divide(GRAMS_PER_GRAIN, MathContext.DECIMAL64).stripTrailingZeros().toPlainString()
            }
        }
        canonical = converted
        // Invalidate Save before publishing incomplete raw input to observers.
        commit(converted)
        // A reentrant reset/unit change owns its newly formatted state.
        if (this.generation == displayed.generation && unit == representedUnit && source.value.bulletGrain == converted) {
            mutable.value = State(text, unit, displayed.generation)
        }
    }

    /** Presets/reset/initialization invalidate callbacks even if canonical mass is unchanged. */
    fun reset() {
        canonical = source.value.bulletGrain
        generation++
        mutable.value = State(display(canonical, unit), unit, generation)
    }

    companion object {
        private val GRAMS_PER_GRAIN = BigDecimal("0.06479891")
        private fun display(canonical: String, unit: BulletWeightUnit): String {
            if (unit == BulletWeightUnit.GRAINS || canonical.isBlank()) return canonical
            val value = canonical.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return canonical
            return BigDecimal.valueOf(value).multiply(GRAMS_PER_GRAIN).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
    }
}
