package com.eli.ballisticspec.ui.favorites.components

import com.eli.ballisticspec.core.model.MvTempNode
import com.eli.ballisticspec.domain.favorites.ProfileFormCalculator

/** Node storage is Celsius/FPS even when the form velocity uses m/s. */
internal fun defaultMvTemperatureNode(rawVelocity: String, isMps: Boolean, nodes: List<MvTempNode>): MvTempNode =
    ProfileFormCalculator.defaultMvTemperatureNode(rawVelocity = rawVelocity, isMps = isMps, nodes = nodes)
