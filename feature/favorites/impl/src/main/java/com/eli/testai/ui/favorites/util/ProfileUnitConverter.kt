package com.eli.testai.ui.favorites.util

import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.util.UnitConverterUtil

/**
 * Delegating helper for shooting profile UI input formatting, wrapping domain [UnitConverterUtil].
 */
object ProfileUnitConverter {

    fun convertYardsToMetersString(yards: Float): String =
        UnitConverterUtil.convertYardsToMetersString(yards)

    fun convertMetersToYardsString(meters: Float): String =
        UnitConverterUtil.convertMetersToYardsString(meters)

    fun fpsToMpsString(fpsStr: String): String =
        UnitConverterUtil.fpsToMpsString(fpsStr)

    fun mpsToFpsString(mpsStr: String): String =
        UnitConverterUtil.mpsToFpsString(mpsStr)

    fun formatDistanceValue(rawYards: Float, unit: DistanceUnit): String =
        UnitConverterUtil.formatDistanceValue(rawYards, unit)

    fun parseDistanceToYards(distanceStr: String, unit: DistanceUnit): Float? =
        UnitConverterUtil.parseDistanceToYards(distanceStr, unit)

    fun filterDecimal(input: String, maxDecimals: Int): String =
        UnitConverterUtil.filterDecimal(input, maxDecimals)

    fun formatWholeOrDecimal(value: Float): String =
        UnitConverterUtil.formatWholeOrDecimal(value)
}

