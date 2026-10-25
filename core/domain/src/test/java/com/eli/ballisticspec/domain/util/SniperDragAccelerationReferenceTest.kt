package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.DragModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SniperDragAccelerationReferenceTest {
    private fun drag(v: Float = 680.58f, mach: Float = 2f, model: DragModel = DragModel.G1,
                     bc: Float = .5f, ratio: Float = 1f) =
        SniperBallisticsSolver.calculateDragAcceleration(v, mach, model, bc, ratio)
    private fun rejects(v: Float = 680.58f, mach: Float = 2f, bc: Float = .5f, ratio: Float = 1f) {
        assertThrows(IllegalArgumentException::class.java) { drag(v, mach, bc = bc, ratio = ratio) }
    }
    @Test fun g1ConventionalSiReference() = assertEquals(376.126204449123195, drag().toDouble(), .01)
    @Test fun g7ConventionalSiReference() = assertEquals(188.887106379910199, drag(model = DragModel.G7).toDouble(), .01)
    @Test fun g1HalfDensityReference() = assertEquals(188.063102224561598, drag(ratio = .5f).toDouble(), .01)
    @Test fun g7HalfDensityReference() = assertEquals(94.443553189955100, drag(model = DragModel.G7, ratio = .5f).toDouble(), .01)
    @Test fun g1BcFloorReference() = assertEquals(18806.3106428099593, drag(bc = .005f).toDouble(), .01)
    @Test fun g7BcFloorReference() = assertEquals(9444.3555300933061, drag(model = DragModel.G7, bc = .005f).toDouble(), .01)
    @Test fun existingBcFloorEqualityControls() {
        for (model in DragModel.entries) assertEquals(drag(model = model, bc = .01f).toBits(), drag(model = model, bc = .005f).toBits())
    }
    @Test fun invalidSpeedRejects() {
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -1f)) rejects(v = x)
    }
    @Test fun invalidMachRejects() {
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -1f)) rejects(mach = x)
    }
    @Test fun invalidDensityRatioRejects() {
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -1f)) rejects(ratio = x)
    }
    @Test fun invalidBcRejects() {
        for (x in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -1f, -0f, 0f)) rejects(bc = x)
    }
    @Test fun zeroSpeedWithExtremeValidOtherInputsIsPositiveZero() {
        assertEquals(0f.toBits(), drag(v = 0f, mach = Float.MAX_VALUE, bc = Float.MIN_VALUE, ratio = Float.MAX_VALUE).toBits())
    }
    @Test fun zeroDensityWithExtremeValidOtherInputsIsPositiveZero() {
        assertEquals(0f.toBits(), drag(v = Float.MAX_VALUE, mach = Float.MAX_VALUE, bc = Float.MIN_VALUE, ratio = 0f).toBits())
    }
    @Test fun zeroSpeedCannotHideInvalidOtherInputs() {
        rejects(v = 0f, mach = Float.NaN)
        rejects(v = 0f, ratio = Float.POSITIVE_INFINITY)
        rejects(v = 0f, bc = 0f)
    }
    @Test fun zeroDensityCannotHideInvalidOtherInputs() {
        rejects(v = Float.POSITIVE_INFINITY, ratio = 0f)
        rejects(mach = -1f, ratio = 0f)
        rejects(bc = -0f, ratio = 0f)
    }
    @Test fun velocityOverflowRejects() = rejects(v = Float.MAX_VALUE)
    @Test fun densityOverflowRejects() = rejects(ratio = Float.MAX_VALUE)
    @Test fun supportedTinyUnderflowIsPositiveZero() {
        assertEquals(0f.toBits(), drag(v = Float.MIN_VALUE, mach = 2f, ratio = Float.MIN_VALUE, bc = Float.MAX_VALUE).toBits())
    }
    @Test fun signedNegativeZeroInputsAreSupportedPositiveZero() {
        assertEquals(0f.toBits(), drag(v = -0f, mach = -0f).toBits())
        assertEquals(0f.toBits(), drag(ratio = -0f).toBits())
    }
}
