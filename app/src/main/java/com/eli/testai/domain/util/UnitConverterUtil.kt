package com.eli.testai.domain.util

import com.eli.testai.domain.model.DistanceUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Domain utility providing centralized physical unit conversions and numeric string formatting.
 */
object UnitConverterUtil {

    fun convertYardsToMeters(yards: Float): Float = yards * 0.9144f

    fun convertMetersToYards(meters: Float): Float = meters / 0.9144f

    fun fpsToMps(fps: Float): Float = fps * 0.3048f

    fun mpsToFps(mps: Float): Float = mps / 0.3048f

    fun convertYardsToMetersString(yards: Float): String {
        val meters = convertYardsToMeters(yards)
        return if (abs(meters - round(meters)) < 0.05f) {
            round(meters).toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", meters)
        }
    }

    fun convertMetersToYardsString(meters: Float): String {
        val yards = convertMetersToYards(meters)
        val roundedYards = round(yards)
        return if (abs(yards - roundedYards) < 0.05f) {
            roundedYards.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", yards)
        }
    }

    fun fpsToMpsString(fpsStr: String): String {
        val fps = fpsStr.toFloatOrNull() ?: return ""
        return fpsToMps(fps).roundToInt().toString()
    }

    fun mpsToFpsString(mpsStr: String): String {
        val mps = mpsStr.toFloatOrNull() ?: return ""
        val fps = mpsToFps(mps)
        val roundedFps = round(fps)
        val tensRounded = round(fps / 10f) * 10f
        return if (abs(fps - tensRounded) < 2.5f) {
            tensRounded.toInt().toString()
        } else {
            roundedFps.toInt().toString()
        }
    }

    fun formatDistanceValue(rawYards: Float, unit: DistanceUnit): String {
        return if (unit == DistanceUnit.METERS) {
            convertYardsToMetersString(rawYards)
        } else {
            formatWholeOrDecimal(rawYards)
        }
    }

    fun parseDistanceToYards(distanceStr: String, unit: DistanceUnit): Float? {
        val raw = distanceStr.toFloatOrNull() ?: return null
        return if (unit == DistanceUnit.METERS) {
            raw * 1.09361f
        } else {
            raw
        }
    }

    fun filterDecimal(input: String, maxDecimals: Int): String {
        val clean = input.filter { it.isDigit() || it == '.' }
        val firstDotIndex = clean.indexOf('.')
        if (firstDotIndex == -1) return clean.take(6)
        val intPart = clean.substring(0, firstDotIndex)
        val decPart = clean.substring(firstDotIndex + 1).replace(".", "").take(maxDecimals)
        return "$intPart.$decPart"
    }

    fun formatWholeOrDecimal(value: Float): String {
        return if (abs(value - round(value)) < 0.05f) {
            round(value).toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }
}
