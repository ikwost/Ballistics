package com.eli.ballisticspec.core.ui.components.picker

/** Complete virtual cycles bounded by LazyColumn's Int item count; huge lists use one cycle. */
internal object WheelPickerIndexMath {
    fun virtualCount(optionCount: Int, isInfinite: Boolean): Int =
        if (isInfinite && optionCount > 1) {
            (optionCount.toLong() * cycleCount(optionCount)).toInt()
        } else optionCount

    fun initialVirtualIndex(optionCount: Int, isInfinite: Boolean, safeInitialIndex: Int): Int =
        if (isInfinite && optionCount > 1) {
            ((cycleCount(optionCount) / 2) * optionCount.toLong() + safeInitialIndex).toInt()
        } else {
            safeInitialIndex
        }

    fun realIndex(virtualIndex: Int, optionCount: Int): Int =
        virtualIndex % optionCount

    private fun cycleCount(optionCount: Int): Long =
        minOf(10_000L, Int.MAX_VALUE.toLong() / optionCount)
}
