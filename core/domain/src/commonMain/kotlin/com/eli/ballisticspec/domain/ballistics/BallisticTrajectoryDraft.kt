package com.eli.ballisticspec.domain.ballistics

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.isMetric

/**
 * Immutable value model and pure state-transition contract for local ballistic trajectory table
 * parameter overrides, unit toggles, and custom distance management.
 *
 * Shared across Android coordinators and iOS TCA `@Reducer` features with zero coroutine or
 * framework state dependencies.
 */
data class BallisticTrajectoryDraft(
    val manualParams: BallisticTrajectoryParams = BallisticTrajectoryParams(),
    val overrides: Set<ProfileOverride> = emptySet(),
    val lastEffectiveUnitSystem: MeasurementUnitSystem = manualParams.unitSystem
) {
    fun withAmmoPreset(preset: AmmoTrajectoryPreset): BallisticTrajectoryDraft = copy(
        manualParams = manualParams.copy(
            ammoPreset = preset,
            muzzleVelocityMps = preset.defaultMuzzleVelocityMps,
            ballisticCoefficientG1 = preset.defaultBCG1,
            sightHeightInches = preset.defaultSightHeightInches,
            bulletWeightGrains = preset.defaultGrain.toFloat()
        ),
        overrides = overrides + setOf(
            ProfileOverride.AMMO_PRESET,
            ProfileOverride.MUZZLE_VELOCITY,
            ProfileOverride.BALLISTIC_COEFFICIENT,
            ProfileOverride.SIGHT_HEIGHT
        )
    )

    fun withZeroDistance(distance: Float): BallisticTrajectoryDraft = copy(
        manualParams = manualDistancesIn(lastEffectiveUnitSystem).copy(
            zeroDistance = distance.coerceAtLeast(1f)
        ),
        overrides = overrides + ProfileOverride.ZERO_DISTANCE
    )

    fun withMuzzleVelocity(velocityMps: Float): BallisticTrajectoryDraft = copy(
        manualParams = manualParams.copy(muzzleVelocityMps = velocityMps),
        overrides = overrides + ProfileOverride.MUZZLE_VELOCITY
    )

    fun withBallisticCoefficient(bcG1: Float): BallisticTrajectoryDraft = copy(
        manualParams = manualParams.copy(ballisticCoefficientG1 = bcG1),
        overrides = overrides + ProfileOverride.BALLISTIC_COEFFICIENT
    )

    fun withSightHeight(sightHeightInches: Float): BallisticTrajectoryDraft = copy(
        manualParams = manualParams.copy(sightHeightInches = sightHeightInches),
        overrides = overrides + ProfileOverride.SIGHT_HEIGHT
    )

    fun withRiserHeight(riserHeightInches: Float): BallisticTrajectoryDraft = copy(
        manualParams = manualParams.copy(riserHeightInches = riserHeightInches),
        overrides = overrides + ProfileOverride.RISER_HEIGHT
    )

    fun withUnitSystem(unitSystem: MeasurementUnitSystem): BallisticTrajectoryDraft {
        if (lastEffectiveUnitSystem == unitSystem) return this
        return copy(
            manualParams = manualDistancesIn(unitSystem),
            overrides = overrides + ProfileOverride.UNIT_SYSTEM,
            lastEffectiveUnitSystem = unitSystem
        )
    }

    fun addingCustomDistance(distance: Float): BallisticTrajectoryDraft {
        val current = manualDistancesIn(lastEffectiveUnitSystem)
        val updated = (current.customDistances + distance).distinct().sorted()
        return copy(manualParams = current.copy(customDistances = updated))
    }

    fun removingCustomDistance(distance: Float): BallisticTrajectoryDraft =
        removingCustomDistance(distance, lastEffectiveUnitSystem)

    fun removingCustomDistance(
        distance: Float,
        representedUnit: MeasurementUnitSystem
    ): BallisticTrajectoryDraft {
        if (representedUnit != lastEffectiveUnitSystem) return this
        val current = manualDistancesIn(lastEffectiveUnitSystem)
        // Use boxed Float.equals so NaN matches NaN and -0.0f/+0.0f stay distinct (O01).
        val updated = current.customDistances.filterNot { it.equals(distance) }
        return copy(manualParams = current.copy(customDistances = updated))
    }

    fun resettingOverrides(): BallisticTrajectoryDraft =
        copy(overrides = emptySet())

    fun withObservedEffectiveUnitSystem(unitSystem: MeasurementUnitSystem): BallisticTrajectoryDraft =
        if (lastEffectiveUnitSystem == unitSystem) this else copy(lastEffectiveUnitSystem = unitSystem)

    fun manualDistancesIn(unitSystem: MeasurementUnitSystem): BallisticTrajectoryParams {
        val current = manualParams
        if (current.unitSystem == unitSystem) return current
        fun convertZero(value: Float): Float = if (current.unitSystem.isMetric) {
            UnitConverterUtil.convertNominalDistanceMetersToYards(value)
        } else {
            UnitConverterUtil.convertNominalDistanceYardsToMeters(value)
        }
        fun convertCustom(value: Float): Float = if (current.unitSystem.isMetric) {
            UnitConverterUtil.metersToYards(value)
        } else {
            UnitConverterUtil.yardsToMeters(value)
        }
        return current.copy(
            unitSystem = unitSystem,
            zeroDistance = convertZero(current.zeroDistance),
            customDistances = current.customDistances.map(::convertCustom)
        )
    }

    companion object {
        const val MAX_CUSTOM_DISTANCE = 2000f

        fun parseValidCustomDistance(rawInput: String): Float? =
            rawInput.toFloatOrNull()?.takeIf { it.isFinite() && it > 0f && it <= MAX_CUSTOM_DISTANCE }
    }
}
