package com.eli.ballisticspec.core.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Model & Domain utility providing centralized physical unit conversions and numeric string formatting.
 */
object UnitConverterUtil {

    const val METERS_PER_YARD = 0.9144f
    const val YARDS_PER_METER = 1.0936133f
    const val CM_PER_INCH = 2.54f
    const val INCHES_PER_CM = 0.393700787f
    const val MPS_PER_FPS = 0.3048f
    const val FPS_PER_MPS = 3.2808399f
    const val MOA_FACTOR_AT_100_YARDS = 1.04719755f
    const val MIL_FACTOR_AT_100_YARDS = 3.6f
    const val MOA_PER_MIL = 3.4377468f
    const val MIL_PER_MOA = 0.2908882f

    fun convertYardsToMeters(yards: Float): Float = yards * METERS_PER_YARD

    fun convertMetersToYards(meters: Float): Float = meters / METERS_PER_YARD

    fun yardsToMeters(yards: Float): Float = convertYardsToMeters(yards)

    fun metersToYards(meters: Float): Float = convertMetersToYards(meters)

    fun inchesToCm(inches: Float): Float = inches * CM_PER_INCH

    fun cmToInches(cm: Float): Float = cm / CM_PER_INCH

    fun inchesToMeters(inches: Float): Float = (inches * CM_PER_INCH) / 100f

    fun metersToInches(meters: Float): Float = (meters * 100f) / CM_PER_INCH

    fun fpsToMps(fps: Float): Float = fps * MPS_PER_FPS

    fun mpsToFps(mps: Float): Float = mps * FPS_PER_MPS

    fun moaToMil(moa: Float): Float = moa * MIL_PER_MOA

    fun milToMoa(mil: Float): Float = mil * MOA_PER_MIL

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

    fun formatDistanceValue(rawDistance: Float, unit: DistanceUnit = DistanceUnit.YARDS): String {
        return formatWholeOrDecimal(rawDistance)
    }

    fun parseDistanceToYards(distanceStr: String, unit: DistanceUnit = DistanceUnit.YARDS): Float? {
        return distanceStr.toFloatOrNull()
    }

    fun filterDecimal(input: String, maxDecimals: Int, allowNegative: Boolean = false): String {
        val hasMinus = allowNegative && input.startsWith('-')
        val clean = input.filter { it.isDigit() || it == '.' }
        val firstDotIndex = clean.indexOf('.')
        val result = if (firstDotIndex == -1) {
            clean.take(6)
        } else {
            val intPart = clean.substring(0, firstDotIndex).take(6)
            val decPart = clean.substring(firstDotIndex + 1).replace(".", "").take(maxDecimals)
            "$intPart.$decPart"
        }
        return if (hasMinus) "-$result" else result
    }

    fun formatWholeOrDecimal(value: Float): String {
        return if (abs(value - round(value)) < 0.05f) {
            round(value).toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }
}
