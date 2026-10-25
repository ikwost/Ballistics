package com.eli.ballisticspec.domain.mapper

import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.VelocityUnit

/** Null means numeric input cannot be represented in the destination Float unit. */
internal fun convertVelocityDisplayText(value: String, from: VelocityUnit, to: VelocityUnit): String? {
    if (from == to) return value
    val numeric = value.toFloatOrNull() ?: return value
    val converted = if (from == VelocityUnit.FEET_PER_SECOND) {
        UnitConverterUtil.fpsToMps(numeric)
    } else {
        UnitConverterUtil.mpsToFps(numeric)
    }
    return converted.takeIf(Float::isFinite)?.toString()
}
