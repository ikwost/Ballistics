package com.eli.ballisticspec.ui.favorites.util

import com.eli.ballisticspec.core.model.BulletDimensionUnit
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.ui.favorites.AddEditProfileUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Represented geometry only; canonical form/storage remains inches. */
class ProfileBulletDimensionEditor(
    private val source: StateFlow<AddEditProfileUiState>,
    settings: Flow<UserSettings>,
    scope: CoroutineScope,
    private val commit: (Field, String) -> Unit
) {
    enum class Field { TWIST, LENGTH }
    data class Value(val text: String, val unit: BulletDimensionUnit, val generation: Long = 0L)
    private val mutable = MutableStateFlow(Field.entries.associateWith {
        Value(canonical(source.value, it), BulletDimensionUnit.INCHES)
    })
    val state: StateFlow<Map<Field, Value>> = mutable.asStateFlow()
    private val canonical = Field.entries.associateWith { canonical(source.value, it) }.toMutableMap()

    init {
        scope.launch {
            combine(source, settings.map { it.bulletDimensionUnit }.distinctUntilChanged()) { form, unit -> form to unit }
                .collect { (form, unit) ->
                    var next = mutable.value
                    for (field in Field.entries) {
                        val text = canonical(form, field)
                        val old = next.getValue(field)
                        // Queued source emissions cannot replace a later synchronous edit.
                        if (text == canonical(source.value, field) && (text != canonical[field] || unit != old.unit)) {
                            canonical[field] = text
                            next = next + (field to Value(display(text, unit), unit, old.generation + 1))
                        }
                    }
                    mutable.value = next
                }
        }
    }

    fun edit(field: Field, raw: String, representedUnit: BulletDimensionUnit, generation: Long) {
        val displayed = mutable.value.getValue(field)
        if (representedUnit != displayed.unit || generation != displayed.generation || raw == displayed.text) return
        // An external canonical replacement may arrive before its collector runs.
        if (canonical(source.value, field) != canonical[field]) return
        val value = raw.toBigDecimalOrNull()
        val factor = if (representedUnit == BulletDimensionUnit.MILLIMETERS) MM_PER_INCH else BigDecimal.ONE
        val low = if (field == Field.TWIST) BigDecimal("5") else BigDecimal("0.20")
        val high = if (field == Field.TWIST) BigDecimal("35") else BigDecimal("3")
        // Compare exact represented decimals before division or Float narrowing. In particular,
        // 76.2 mm is exactly 3 inches, while 76.200000000000000001 mm is outside.
        val text = when {
            value == null -> raw.takeIf { it.toFloatOrNull()?.isFinite() != true } ?: ""
            value < low.multiply(factor) || value > high.multiply(factor) -> ""
            representedUnit == BulletDimensionUnit.INCHES -> UnitConverterUtil.filterDecimal(raw,
                maxDecimals = if (field == Field.TWIST) 2 else 3)
            else -> value.divide(MM_PER_INCH, MathContext.DECIMAL64).stripTrailingZeros().toPlainString()
        }
        canonical[field] = text
        // Existing canonical validation/Save must change before raw display publication.
        commit(field, text)
        if (mutable.value.getValue(field) == displayed && canonical(source.value, field) == text) {
            mutable.value = mutable.value + (field to displayed.copy(text = if (representedUnit == BulletDimensionUnit.INCHES && value != null && text.isNotEmpty()) text else raw))
        }
    }

    /** Presets/reset/init invalidate callbacks even when the canonical dimensions are unchanged. */
    fun reset() {
        mutable.value = mutable.value.mapValues { (field, old) ->
            val text = canonical(source.value, field)
            canonical[field] = text
            Value(display(text, old.unit), old.unit, old.generation + 1)
        }
    }

    companion object {
        // Exact decimal definition of the inch, not a Float approximation.
        private val MM_PER_INCH = BigDecimal("25.4")
        private fun display(text: String, unit: BulletDimensionUnit): String {
            if (unit == BulletDimensionUnit.INCHES) return text
            if (text.toDoubleOrNull()?.isFinite() != true) return text
            val value = text.toBigDecimalOrNull() ?: return text
            return value.multiply(MM_PER_INCH).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
        fun canonical(state: AddEditProfileUiState, field: Field) = when (field) {
            Field.TWIST -> state.barrelTwistInches
            Field.LENGTH -> state.bulletLengthInches
        }
    }
}