package com.eli.ballisticspec.core.ui.components.picker

import org.junit.Assert.assertEquals
import org.junit.Test

class BallisticWheelIndexBoundaryTest {
    @Test fun ordinaryInfiniteCount() = assertEquals(30_000, WheelPickerIndexMath.virtualCount(3, true))
    @Test fun ordinaryInfiniteStart() = assertEquals(15_002, WheelPickerIndexMath.initialVirtualIndex(3, true, 2))
    @Test fun finiteCount() = assertEquals(3, WheelPickerIndexMath.virtualCount(3, false))
    @Test fun finiteStart() = assertEquals(2, WheelPickerIndexMath.initialVirtualIndex(3, false, 2))
    @Test fun singletonCount() = assertEquals(1, WheelPickerIndexMath.virtualCount(1, true))
    @Test fun singletonStart() = assertEquals(0, WheelPickerIndexMath.initialVirtualIndex(1, true, 0))
    @Test fun firstOverflowCountUsesCompleteRepresentableCycles() = assertEquals(2_147_275_251, WheelPickerIndexMath.virtualCount(214_749, true))
    @Test fun firstOverflowStartUsesHalfTheCompleteCycles() = assertEquals(1_073_530_251, WheelPickerIndexMath.initialVirtualIndex(214_749, true, 0))
    @Test fun maximumCountUsesOneCycle() = assertEquals(Int.MAX_VALUE, WheelPickerIndexMath.virtualCount(Int.MAX_VALUE, true))
    @Test fun maximumCountStartRetainsInitialIndex() = assertEquals(7, WheelPickerIndexMath.initialVirtualIndex(Int.MAX_VALUE, true, 7))
    @Test fun maximumCountModuloRetainsValidIndex() = assertEquals(7, WheelPickerIndexMath.realIndex(7, Int.MAX_VALUE))
    @Test fun ordinaryModuloWraps() = assertEquals(2, WheelPickerIndexMath.realIndex(15_002, 3))
}
