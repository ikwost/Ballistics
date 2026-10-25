package com.eli.ballisticspec.ui.favorites.components

import com.eli.ballisticspec.core.model.MvTempNode
import com.eli.ballisticspec.core.model.UnitConverterUtil

/** Node storage is Celsius/FPS even when the form velocity uses m/s. */
internal fun defaultMvTemperatureNode(rawVelocity: String, isMps: Boolean, nodes: List<MvTempNode>): MvTempNode {
    val fps = rawVelocity.toFloatOrNull()?.let { if (isMps) UnitConverterUtil.mpsToFps(it) else it } ?: 2800f
    val celsius = if (nodes.isEmpty()) 15f else nodes.last().temperatureCelsius + 10f
    return MvTempNode(celsius, fps)
}
