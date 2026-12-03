package com.eli.ballisticspec.domain.ballistics

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ProfileOverride
import com.eli.ballisticspec.core.model.UnitConverterUtil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BallisticTrajectoryDraftContractTest {

    @Test
    fun scalarParameterUpdatesSetMatchingOverridesAndFields() {
        val base = BallisticTrajectoryDraft()

        val withAmmo = base.withAmmoPreset(AmmoTrajectoryPreset.WIN_308_M118LR)
        assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, withAmmo.manualParams.ammoPreset)
        assertEquals(
            AmmoTrajectoryPreset.WIN_308_M118LR.defaultMuzzleVelocityMps,
            withAmmo.manualParams.muzzleVelocityMps
        )
        assertEquals(
            AmmoTrajectoryPreset.WIN_308_M118LR.defaultBCG1,
            withAmmo.manualParams.ballisticCoefficientG1
        )
        assertEquals(
            AmmoTrajectoryPreset.WIN_308_M118LR.defaultSightHeightInches,
            withAmmo.manualParams.sightHeightInches
        )
        assertEquals(
            AmmoTrajectoryPreset.WIN_308_M118LR.defaultGrain.toFloat(),
            withAmmo.manualParams.bulletWeightGrains
        )
        assertEquals(
            setOf(
                ProfileOverride.AMMO_PRESET,
                ProfileOverride.MUZZLE_VELOCITY,
                ProfileOverride.BALLISTIC_COEFFICIENT,
                ProfileOverride.SIGHT_HEIGHT
            ),
            withAmmo.overrides
        )

        val updated = base
            .withZeroDistance(0.25f)
            .withMuzzleVelocity(905f)
            .withBallisticCoefficient(0.530f)
            .withSightHeight(2.8f)
            .withRiserHeight(0.49f)
        assertEquals(1f, updated.manualParams.zeroDistance)
        assertEquals(905f, updated.manualParams.muzzleVelocityMps)
        assertEquals(0.530f, updated.manualParams.ballisticCoefficientG1)
        assertEquals(2.8f, updated.manualParams.sightHeightInches)
        assertEquals(0.49f, updated.manualParams.riserHeightInches)
        assertEquals(
            setOf(
                ProfileOverride.ZERO_DISTANCE,
                ProfileOverride.MUZZLE_VELOCITY,
                ProfileOverride.BALLISTIC_COEFFICIENT,
                ProfileOverride.SIGHT_HEIGHT,
                ProfileOverride.RISER_HEIGHT
            ),
            updated.overrides
        )

        val reset = updated.resettingOverrides()
        assertTrue(reset.overrides.isEmpty())
        assertEquals(updated.manualParams, reset.manualParams)
    }

    @Test
    fun unitToggleReturnsSameInstanceWhenUnchangedAndConvertsDistancesWhenChanged() {
        val metricDraft = BallisticTrajectoryDraft(
            manualParams = BallisticTrajectoryParams(
                unitSystem = MeasurementUnitSystem.METRIC,
                zeroDistance = 100f,
                customDistances = listOf(100f, 300f)
            )
        )
        assertTrue(metricDraft.withUnitSystem(MeasurementUnitSystem.METRIC) === metricDraft)

        val imperialDraft = metricDraft.withUnitSystem(MeasurementUnitSystem.IMPERIAL)
        assertEquals(MeasurementUnitSystem.IMPERIAL, imperialDraft.manualParams.unitSystem)
        assertEquals(MeasurementUnitSystem.IMPERIAL, imperialDraft.lastEffectiveUnitSystem)
        assertTrue(ProfileOverride.UNIT_SYSTEM in imperialDraft.overrides)
        assertEquals(
            UnitConverterUtil.convertNominalDistanceMetersToYards(100f),
            imperialDraft.manualParams.zeroDistance
        )
        assertEquals(
            listOf(
                UnitConverterUtil.metersToYards(100f),
                UnitConverterUtil.metersToYards(300f)
            ),
            imperialDraft.manualParams.customDistances
        )
    }

    @Test
    fun addingAndRemovingCustomDistancesEnforcesObservedUnitSyncAndDeduplication() {
        val observedImperial = BallisticTrajectoryDraft(
            manualParams = BallisticTrajectoryParams(
                unitSystem = MeasurementUnitSystem.METRIC,
                zeroDistance = 100f,
                customDistances = listOf(200f)
            )
        ).withObservedEffectiveUnitSystem(MeasurementUnitSystem.IMPERIAL)

        val added = observedImperial
            .addingCustomDistance(500f)
            .addingCustomDistance(250f)
            .addingCustomDistance(500f)

        assertEquals(MeasurementUnitSystem.IMPERIAL, added.manualParams.unitSystem)
        assertEquals(
            listOf(250f, UnitConverterUtil.metersToYards(200f), 500f).sorted(),
            added.manualParams.customDistances
        )
    }

    @Test
    fun removeCustomDistancePreservesO01BoxedFloatIdentityAndRepresentedUnitGuard() {
        val draft = BallisticTrajectoryDraft(
            manualParams = BallisticTrajectoryParams(
                unitSystem = MeasurementUnitSystem.METRIC,
                customDistances = listOf(100f, 100.02f, 100.00001f)
            ),
            lastEffectiveUnitSystem = MeasurementUnitSystem.METRIC
        )

        // Mismatched displayed unit must be ignored without mutation.
        assertTrue(draft.removingCustomDistance(100f, MeasurementUnitSystem.IMPERIAL) === draft)

        val without100 = draft.removingCustomDistance(100f, MeasurementUnitSystem.METRIC)
        assertEquals(listOf(100.02f, 100.00001f), without100.manualParams.customDistances)

        val withSpecialValues = BallisticTrajectoryDraft(
            manualParams = BallisticTrajectoryParams(
                unitSystem = MeasurementUnitSystem.METRIC,
                customDistances = listOf(-0.0f, 0.0f, Float.NaN, Float.POSITIVE_INFINITY, 250f)
            ),
            lastEffectiveUnitSystem = MeasurementUnitSystem.METRIC
        )

        val removedNaN = withSpecialValues.removingCustomDistance(Float.NaN, MeasurementUnitSystem.METRIC)
        assertEquals(4, removedNaN.manualParams.customDistances.size)
        assertTrue(removedNaN.manualParams.customDistances.none { it.isNaN() })

        val removedInf = removedNaN.removingCustomDistance(
            Float.POSITIVE_INFINITY,
            MeasurementUnitSystem.METRIC
        )
        assertEquals(3, removedInf.manualParams.customDistances.size)

        val removedNegZero = removedInf.removingCustomDistance(-0.0f, MeasurementUnitSystem.METRIC)
        assertEquals(2, removedNegZero.manualParams.customDistances.size)
        assertEquals(0.0f.toBits(), removedNegZero.manualParams.customDistances[0].toBits())
        assertEquals(250f, removedNegZero.manualParams.customDistances[1])

        // Removing an absent NaN keeps existing neighbors untouched.
        val afterAbsentNaN = removedNegZero.removingCustomDistance(Float.NaN, MeasurementUnitSystem.METRIC)
        assertEquals(removedNegZero.manualParams.customDistances, afterAbsentNaN.manualParams.customDistances)
    }

    @Test
    fun parseValidCustomDistanceEnforcesPositiveFiniteUpperBound() {
        assertEquals(150.5f, BallisticTrajectoryDraft.parseValidCustomDistance("150.5"))
        assertEquals(2000f, BallisticTrajectoryDraft.parseValidCustomDistance("2000"))
        assertNull(BallisticTrajectoryDraft.parseValidCustomDistance(""))
        assertNull(BallisticTrajectoryDraft.parseValidCustomDistance("0"))
        assertNull(BallisticTrajectoryDraft.parseValidCustomDistance("-10"))
        assertNull(BallisticTrajectoryDraft.parseValidCustomDistance("2000.1"))
        assertNull(BallisticTrajectoryDraft.parseValidCustomDistance("NaN"))
        assertNull(BallisticTrajectoryDraft.parseValidCustomDistance("Infinity"))
    }
}
