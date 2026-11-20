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

    fun stadiametricFactor(unit: AngularCorrectionUnit): Double = unit.stadiametricFactorCmToMeters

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

    // Bullet Weight
    const val GRAINS_PER_GRAM = 15.4323584f
    const val GRAMS_PER_GRAIN = 0.06479891f

    fun grainsToGrams(grains: Float): Float = grains * GRAMS_PER_GRAIN
    fun gramsToGrains(grams: Float): Float = grams * GRAINS_PER_GRAM

    // Temperature
    fun celsiusToFahrenheit(celsius: Float): Float = (celsius * 9f / 5f) + 32f
    fun fahrenheitToCelsius(fahrenheit: Float): Float = (fahrenheit - 32f) * 5f / 9f

    // Atmospheric Pressure
    const val HPA_PER_INHG = 33.86389f
    const val INHG_PER_HPA = 0.02952998f
    const val MMHG_PER_INHG = 25.4f
    const val INHG_PER_MMHG = 0.03937008f
    const val PSI_PER_INHG = 0.491154f
    const val INHG_PER_PSI = 2.036021f

    fun inHgToHpa(inHg: Float): Float = inHg * HPA_PER_INHG
    fun hpaToInHg(hpa: Float): Float = hpa * INHG_PER_HPA
    fun inHgToMmHg(inHg: Float): Float = inHg * MMHG_PER_INHG
    fun mmHgToInHg(mmHg: Float): Float = mmHg * INHG_PER_MMHG
    fun inHgToPsi(inHg: Float): Float = inHg * PSI_PER_INHG
    fun psiToInHg(psi: Float): Float = psi * INHG_PER_PSI

    // Altitude
    const val FEET_PER_METER = 3.2808399f
    const val METERS_PER_FOOT = 0.3048f

    fun feetToMeters(feet: Float): Float = feet * METERS_PER_FOOT
    fun metersToFeet(meters: Float): Float = meters * FEET_PER_METER

    // Wind Speed
    const val MPS_PER_MPH = 0.44704f
    const val MPH_PER_MPS = 2.2369363f
    const val KNOTS_PER_MPH = 0.868976f
    const val MPH_PER_KNOT = 1.150779f
    const val KMH_PER_MPH = 1.609344f
    const val MPH_PER_KMH = 0.621371f

    fun mphToMps(mph: Float): Float = mph * MPS_PER_MPH
    fun mpsToMph(mps: Float): Float = mps * MPH_PER_MPS
    fun mphToKnots(mph: Float): Float = mph * KNOTS_PER_MPH
    fun knotsToMph(knots: Float): Float = knots * MPH_PER_KNOT
    fun mphToKmh(mph: Float): Float = mph * KMH_PER_MPH
    fun kmhToMph(kmh: Float): Float = kmh * MPH_PER_KMH

    // Energy
    const val JOULES_PER_FT_LB = 1.355818f
    const val FT_LBS_PER_JOULE = 0.737562f

    fun ftLbsToJoules(ftLbs: Float): Float = ftLbs * JOULES_PER_FT_LB
    fun joulesToFtLbs(joules: Float): Float = joules * FT_LBS_PER_JOULE
}

