package com.eli.ballisticspec.ui.favorites.util

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.AddEditProfileUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

/** Display drafts only; profile strings retain Celsius, hPa and signed m/s. */
class ProfileEnvironmentUnitEditor(
    private val source: StateFlow<AddEditProfileUiState>,
    settings: Flow<UserSettings>,
    scope: CoroutineScope,
    private val commit: (Field, String) -> Unit
) {
    enum class Field { TEMPERATURE, POWDER_TEMPERATURE, PRESSURE, CROSSWIND }
    data class Value(val text: String, val unit: Enum<*>, val generation: Long = 0L) {
        val symbol: String get() = when (unit) {
            is TemperatureUnit -> unit.symbol
            is PressureUnit -> unit.symbol
            is WindSpeedUnit -> unit.symbol
            else -> error("Unsupported environment unit")
        }
    }
    private val mutable = MutableStateFlow(Field.entries.associateWith {
        Value(canonical(source.value, it), when (it) {
            Field.TEMPERATURE, Field.POWDER_TEMPERATURE -> TemperatureUnit.CELSIUS
            Field.PRESSURE -> PressureUnit.HECTOPASCALS
            Field.CROSSWIND -> WindSpeedUnit.METERS_PER_SECOND
        })
    })
    val state: StateFlow<Map<Field, Value>> = mutable.asStateFlow()
    private val canonical = Field.entries.associateWith { canonical(source.value, it) }.toMutableMap()

    init {
        scope.launch {
            combine(source, settings) { form, preferences -> form to preferences }
                .collect { (form, preferences) ->
                    var next = mutable.value
                    for (field in Field.entries) {
                        val text = canonical(form, field)
                        val unit = when (field) {
                            Field.TEMPERATURE, Field.POWDER_TEMPERATURE -> preferences.temperatureUnit
                            Field.PRESSURE -> preferences.pressureUnit
                            Field.CROSSWIND -> preferences.windSpeedUnit
                        }
                        val old = next.getValue(field)
                        // Ignore queued source emissions older than a synchronous edit.
                        if (text == canonical(source.value, field) && (text != canonical[field] || unit != old.unit)) {
                            canonical[field] = text
                            next = next + (field to Value(display(text, unit), unit, old.generation + 1))
                        }
                    }
                    mutable.value = next
                }
        }
    }

    fun edit(field: Field, raw: String, representedUnit: Enum<*>, generation: Long) {
        val displayed = mutable.value.getValue(field)
        if (representedUnit != displayed.unit || generation != displayed.generation || raw == displayed.text) return
        val parsed = raw.toDoubleOrNull()?.takeIf { it.isFinite() }
        val converted = parsed?.let { toCanonical(it, representedUnit) }
        val range = when (field) {
            Field.TEMPERATURE -> -50.0..60.0
            Field.POWDER_TEMPERATURE -> -50.0..70.0
            Field.PRESSURE -> 300.0..1100.0
            Field.CROSSWIND -> -45.0..45.0
        }
        // Invalid represented text must not acquire a valid canonical interpretation.
        val text = when {
            converted == null -> raw
            !converted.isFinite() || converted !in range -> ""
            isCanonical(representedUnit) -> raw
            else -> plain(converted)
        }
        canonical[field] = text
        // Save validation is updated before observers can receive this raw draft.
        commit(field, text)
        if (mutable.value.getValue(field) == displayed && canonical(source.value, field) == text) {
            mutable.value = mutable.value + (field to displayed.copy(text = raw))
        }
    }

    /** Reset and reinitialization invalidate even same-value callbacks. */
    fun reset() {
        mutable.value = mutable.value.mapValues { (field, old) ->
            val text = canonical(source.value, field)
            canonical[field] = text
            Value(display(text, old.unit), old.unit, old.generation + 1)
        }
    }
    companion object {
        private fun isCanonical(unit: Enum<*>) = unit == TemperatureUnit.CELSIUS ||
            unit == PressureUnit.HECTOPASCALS || unit == WindSpeedUnit.METERS_PER_SECOND

        // Double arithmetic prevents Float overflow/rounding from admitting out-of-range input.
        // Factors come from the shared unit converter; no profile storage units change.
        private fun factor(unit: Enum<*>): Double = when (unit) {
            PressureUnit.INCHES_OF_MERCURY -> UnitConverterUtil.HPA_PER_INHG.toDouble()
            PressureUnit.MILLIMETERS_OF_MERCURY -> UnitConverterUtil.HPA_PER_INHG.toDouble() / UnitConverterUtil.MMHG_PER_INHG
            PressureUnit.POUNDS_PER_SQUARE_INCH -> UnitConverterUtil.HPA_PER_INHG.toDouble() / UnitConverterUtil.PSI_PER_INHG
            WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.MPS_PER_MPH.toDouble()
            WindSpeedUnit.KNOTS -> UnitConverterUtil.MPH_PER_KNOT.toDouble() * UnitConverterUtil.MPS_PER_MPH
            WindSpeedUnit.KILOMETERS_PER_HOUR -> UnitConverterUtil.MPS_PER_MPH.toDouble() / UnitConverterUtil.KMH_PER_MPH
            else -> 1.0
        }
        private fun toCanonical(value: Double, unit: Enum<*>) =
            if (unit == TemperatureUnit.FAHRENHEIT) (value - 32.0) * 5.0 / 9.0 else value * factor(unit)
        private fun plain(value: Double) = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        private fun display(text: String, unit: Enum<*>): String {
            if (isCanonical(unit)) return text
            val value = text.toDoubleOrNull()?.takeIf { it.isFinite() } ?: return text
            val represented = if (unit == TemperatureUnit.FAHRENHEIT) value * 9.0 / 5.0 + 32.0 else value / factor(unit)
            if (!represented.isFinite()) return text
            return BigDecimal.valueOf(represented).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
        fun canonical(state: AddEditProfileUiState, field: Field): String = when (field) {
            Field.TEMPERATURE -> state.zeroTemperatureCelsius
            Field.POWDER_TEMPERATURE -> state.zeroPowderTempCelsius
            Field.PRESSURE -> state.zeroPressureHpa
            Field.CROSSWIND -> state.zeroCrosswindMps
        }
    }
}
