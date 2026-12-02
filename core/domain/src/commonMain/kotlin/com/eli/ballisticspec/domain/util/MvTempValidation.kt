package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.MvTempNode

/** Stored nodes use Celsius and FPS; equal represented temperatures are ambiguous. */
fun isMvTempTableValid(table: List<MvTempNode>): Boolean {
    val temperatures = HashSet<Float>()
    return table.all { node ->
        node.temperatureCelsius.isFinite() && node.velocityFps.isFinite() &&
            node.velocityFps > 0f &&
            temperatures.add(if (node.temperatureCelsius == 0f) 0f else node.temperatureCelsius)
    }
}
