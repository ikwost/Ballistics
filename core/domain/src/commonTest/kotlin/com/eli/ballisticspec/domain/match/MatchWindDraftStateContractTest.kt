package com.eli.ballisticspec.domain.match

import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.WindSpeedUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchWindDraftStateContractTest {

    @Test
    fun blankAndZeroRemainDistinctAcrossAllUnits() {
        var state = MatchWindDraftState(representedUnit = WindSpeedUnit.METERS_PER_SECOND)
        assertTrue(state.valid)
        assertNull(state.canonicalMps)

        for (unit in WindSpeedUnit.entries) {
            state = state.withRepresentedUnit(unit)
            assertEquals("", state.rawText)
            assertNull(state.canonicalMps)
            assertTrue(state.valid)
        }

        state = state.withRawText("0")
        for (unit in WindSpeedUnit.entries) {
            state = state.withRepresentedUnit(unit)
            assertEquals(0f, state.canonicalMps)
            assertTrue(state.valid)
        }
    }

    @Test
    fun trailingDecimalAndExactUnitEchoPreserveCanonicalValue() {
        val state = MatchWindDraftState(representedUnit = WindSpeedUnit.MILES_PER_HOUR)
            .withRawText("10.")
        val canonical = state.canonicalMps
        assertEquals(10.0 * UnitConverterUtil.MPS_PER_MPH.toDouble(), canonical!!.toDouble(), 1e-6)
        assertTrue(state.withRepresentedUnit(WindSpeedUnit.MILES_PER_HOUR) === state)

        for (unit in WindSpeedUnit.entries) {
            val formatted = state.withRepresentedUnit(unit).rawText
            val roundTripped = MatchWindDraftState(representedUnit = unit).withRawText(formatted)
            assertTrue(roundTripped.valid)
        }

        // Exact locale-independent US decimal formatting parity: 4.5 m/s -> 10.1 mph.
        assertEquals("10.1", MatchWindDraftState.formatWindSpeed(4.5f, WindSpeedUnit.MILES_PER_HOUR))
    }

    @Test
    fun invalidRawTextIsRetainedAcrossUnitSwitchesAndRecoversCleanly() {
        var state = MatchWindDraftState(representedUnit = WindSpeedUnit.METERS_PER_SECOND)
            .withRawText("5")
            .withRawText("60")
        assertFalse(state.valid)
        assertNull(state.canonicalMps)

        for (unit in WindSpeedUnit.entries) {
            state = state.withRepresentedUnit(unit)
            assertEquals("60", state.rawText)
            assertFalse(state.valid)
            assertNull(state.canonicalMps)
        }

        state = state.withRawText("10")
        assertTrue(state.valid)
        assertEquals(
            (10.0 * UnitConverterUtil.MPH_PER_KMH.toDouble() * UnitConverterUtil.MPS_PER_MPH.toDouble()).toFloat(),
            state.canonicalMps
        )

        state = state.withRepresentedUnit(WindSpeedUnit.METERS_PER_SECOND).withRawText("10")
        assertTrue(state.valid)
        assertEquals(10f, state.canonicalMps)
    }

    @Test
    fun strictBoundsRejectNonFiniteUnderflowNegativeAndInvalidSyntaxWithoutEpsilon() {
        for (unit in WindSpeedUnit.entries) {
            val base = MatchWindDraftState(representedUnit = unit)
            for (bad in listOf(
                "NaN", "Infinity", "-Infinity", "1e400",
                "-1e-999", "-0.000000000000001", "n/a",
                "4,5", " 5", "10f", ".", "1e", "1e+"
            )) {
                val next = base.withRawText(bad)
                assertFalse(next.valid, "Expected invalid for $unit: $bad")
                assertNull(next.canonicalMps)
            }

            val factor = when (unit) {
                WindSpeedUnit.METERS_PER_SECOND -> 1.0
                WindSpeedUnit.MILES_PER_HOUR -> UnitConverterUtil.MPS_PER_MPH.toDouble()
                WindSpeedUnit.KNOTS ->
                    UnitConverterUtil.MPH_PER_KNOT.toDouble() * UnitConverterUtil.MPS_PER_MPH.toDouble()
                WindSpeedUnit.KILOMETERS_PER_HOUR ->
                    UnitConverterUtil.MPH_PER_KMH.toDouble() * UnitConverterUtil.MPS_PER_MPH.toDouble()
            }
            assertTrue(base.withRawText((49.999999 / factor).toString()).valid)
            assertFalse(base.withRawText((50.000001 / factor).toString()).valid)
        }

        val mpsBase = MatchWindDraftState(representedUnit = WindSpeedUnit.METERS_PER_SECOND)
        assertFalse(mpsBase.withRawText("50.00000001").valid)
        assertFalse(mpsBase.withRawText("-0.00000001").valid)
        assertTrue(mpsBase.withRawText("50").valid)
        assertEquals(50f, mpsBase.withRawText("50").canonicalMps)
    }
}
