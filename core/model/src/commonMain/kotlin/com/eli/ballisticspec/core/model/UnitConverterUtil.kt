package com.eli.ballisticspec.core.model

import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Model & Domain utility providing centralized physical unit conversions and numeric string formatting.
 */
object UnitConverterUtil {

    const val METERS_PER_YARD = PhysicalUnitConversions.METERS_PER_YARD
    const val YARDS_PER_METER = PhysicalUnitConversions.YARDS_PER_METER
    const val CM_PER_INCH = PhysicalUnitConversions.CM_PER_INCH
    const val INCHES_PER_CM = PhysicalUnitConversions.INCHES_PER_CM
    const val MPS_PER_FPS = PhysicalUnitConversions.MPS_PER_FPS
    const val FPS_PER_MPS = PhysicalUnitConversions.FPS_PER_MPS
    const val MOA_FACTOR_AT_100_YARDS = 1.04719755f
    const val MIL_FACTOR_AT_100_YARDS = 3.6f
    const val MOA_PER_MIL = 3.4377468f
    const val MIL_PER_MOA = 0.2908882f
    const val DEFAULT_DISTANCE_VALUE = 100.0f
    const val DEFAULT_YARDS_IN_METERS = DEFAULT_DISTANCE_VALUE * METERS_PER_YARD
    const val DEFAULT_METERS_IN_YARDS = DEFAULT_DISTANCE_VALUE / METERS_PER_YARD

    fun isDefaultHundredDistance(value: Float): Boolean {
        return abs(value - DEFAULT_DISTANCE_VALUE) < 0.05f ||
            abs(value - DEFAULT_YARDS_IN_METERS) < 0.05f ||
            abs(value - DEFAULT_METERS_IN_YARDS) < 0.05f
    }

    fun convertNominalDistanceYardsToMeters(yards: Float): Float {
        return if (isDefaultHundredDistance(yards)) DEFAULT_DISTANCE_VALUE else convertYardsToMeters(yards)
    }

    fun convertNominalDistanceMetersToYards(meters: Float): Float {
        return if (isDefaultHundredDistance(meters)) DEFAULT_DISTANCE_VALUE else convertMetersToYards(meters)
    }

    fun convertYardsToMeters(yards: Float): Float = PhysicalUnitConversions.convertYardsToMeters(yards)

    fun convertMetersToYards(meters: Float): Float = PhysicalUnitConversions.convertMetersToYards(meters)

    fun yardsToMeters(yards: Float): Float = convertYardsToMeters(yards)

    fun metersToYards(meters: Float): Float = convertMetersToYards(meters)

    fun inchesToCm(inches: Float): Float = PhysicalUnitConversions.inchesToCm(inches)

    fun cmToInches(cm: Float): Float = PhysicalUnitConversions.cmToInches(cm)

    fun inchesToMeters(inches: Float): Float = PhysicalUnitConversions.inchesToMeters(inches)

    fun metersToInches(meters: Float): Float = PhysicalUnitConversions.metersToInches(meters)

    fun fpsToMps(fps: Float): Float = PhysicalUnitConversions.fpsToMps(fps)

    fun mpsToFps(mps: Float): Float = PhysicalUnitConversions.mpsToFps(mps)

    fun moaToMil(moa: Float): Float = moa * MIL_PER_MOA

    fun milToMoa(mil: Float): Float = mil * MOA_PER_MIL

    fun stadiametricFactor(unit: AngularCorrectionUnit): Double = unit.stadiametricFactorCmToMeters

    fun convertYardsToMetersString(yards: Float): String {
        val meters = convertYardsToMeters(yards)
        return if (abs(meters - round(meters)) < 0.05f) {
            round(meters).toInt().toString()
        } else {
            formatOneDecimal(meters)
        }
    }

    fun convertMetersToYardsString(meters: Float): String {
        val yards = convertMetersToYards(meters)
        val roundedYards = round(yards)
        return if (abs(yards - roundedYards) < 0.05f) {
            roundedYards.toInt().toString()
        } else {
            formatOneDecimal(yards)
        }
    }

    fun fpsToMpsString(fpsStr: String): String {
        val fps = fpsStr.toFloatOrNull() ?: return ""
        val mps = fpsToMps(fps)
        if (!mps.isFinite() || mps.toDouble() < Int.MIN_VALUE.toDouble() || mps.toDouble() > Int.MAX_VALUE.toDouble()) return ""
        return mps.roundToInt().toString()
    }

    fun mpsToFpsString(mpsStr: String): String {
        val mps = mpsStr.toFloatOrNull() ?: return ""
        val fps = mpsToFps(mps)
        if (!fps.isFinite() || fps.toDouble() < Int.MIN_VALUE.toDouble() || fps.toDouble() > Int.MAX_VALUE.toDouble()) return ""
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
        val normalized = input.trim().replace(',', '.')
        val hasMinus = allowNegative && normalized.startsWith('-')
        val clean = normalized.filter { it.isDigit() || it == '.' }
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
            formatOneDecimal(value)
        }
    }

    private fun formatOneDecimal(value: Float): String =
        if (value.isFinite()) PortableDecimalFormatter.formatFixedUs(value.toDouble(), 1) else value.toString()

    // Bullet Weight
    const val GRAINS_PER_GRAM = PhysicalUnitConversions.GRAINS_PER_GRAM
    const val GRAMS_PER_GRAIN = PhysicalUnitConversions.GRAMS_PER_GRAIN

    fun grainsToGrams(grains: Float): Float = PhysicalUnitConversions.grainsToGrams(grains)
    fun gramsToGrains(grams: Float): Float = PhysicalUnitConversions.gramsToGrains(grams)

    // Temperature
    fun celsiusToFahrenheit(celsius: Float): Float = PhysicalUnitConversions.celsiusToFahrenheit(celsius)
    fun fahrenheitToCelsius(fahrenheit: Float): Float = PhysicalUnitConversions.fahrenheitToCelsius(fahrenheit)

    // Atmospheric Pressure
    const val HPA_PER_INHG = PhysicalUnitConversions.HPA_PER_INHG
    const val INHG_PER_HPA = PhysicalUnitConversions.INHG_PER_HPA
    const val MMHG_PER_INHG = PhysicalUnitConversions.MMHG_PER_INHG
    const val INHG_PER_MMHG = PhysicalUnitConversions.INHG_PER_MMHG
    const val PSI_PER_INHG = PhysicalUnitConversions.PSI_PER_INHG
    const val INHG_PER_PSI = PhysicalUnitConversions.INHG_PER_PSI

    fun inHgToHpa(inHg: Float): Float = PhysicalUnitConversions.inHgToHpa(inHg)
    fun hpaToInHg(hpa: Float): Float = PhysicalUnitConversions.hpaToInHg(hpa)
    fun inHgToMmHg(inHg: Float): Float = PhysicalUnitConversions.inHgToMmHg(inHg)
    fun mmHgToInHg(mmHg: Float): Float = PhysicalUnitConversions.mmHgToInHg(mmHg)
    fun inHgToPsi(inHg: Float): Float = PhysicalUnitConversions.inHgToPsi(inHg)
    fun psiToInHg(psi: Float): Float = PhysicalUnitConversions.psiToInHg(psi)

    // Altitude
    const val FEET_PER_METER = PhysicalUnitConversions.FEET_PER_METER
    const val METERS_PER_FOOT = PhysicalUnitConversions.METERS_PER_FOOT

    fun feetToMeters(feet: Float): Float = PhysicalUnitConversions.feetToMeters(feet)
    fun metersToFeet(meters: Float): Float = PhysicalUnitConversions.metersToFeet(meters)

    // Wind Speed
    const val MPS_PER_MPH = PhysicalUnitConversions.MPS_PER_MPH
    const val MPH_PER_MPS = PhysicalUnitConversions.MPH_PER_MPS
    const val KNOTS_PER_MPH = PhysicalUnitConversions.KNOTS_PER_MPH
    const val MPH_PER_KNOT = PhysicalUnitConversions.MPH_PER_KNOT
    const val KMH_PER_MPH = PhysicalUnitConversions.KMH_PER_MPH
    const val MPH_PER_KMH = PhysicalUnitConversions.MPH_PER_KMH

    fun mphToMps(mph: Float): Float = PhysicalUnitConversions.mphToMps(mph)
    fun mpsToMph(mps: Float): Float = PhysicalUnitConversions.mpsToMph(mps)
    fun mphToKnots(mph: Float): Float = PhysicalUnitConversions.mphToKnots(mph)
    fun knotsToMph(knots: Float): Float = PhysicalUnitConversions.knotsToMph(knots)
    fun mphToKmh(mph: Float): Float = PhysicalUnitConversions.mphToKmh(mph)
    fun kmhToMph(kmh: Float): Float = PhysicalUnitConversions.kmhToMph(kmh)

    // Energy
    const val JOULES_PER_FT_LB = PhysicalUnitConversions.JOULES_PER_FT_LB
    const val FT_LBS_PER_JOULE = PhysicalUnitConversions.FT_LBS_PER_JOULE

    fun ftLbsToJoules(ftLbs: Float): Float = PhysicalUnitConversions.ftLbsToJoules(ftLbs)
    fun joulesToFtLbs(joules: Float): Float = PhysicalUnitConversions.joulesToFtLbs(joules)
}
