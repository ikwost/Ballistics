package com.eli.ballisticspec.core.model

/** General physical-unit conversions shared by models and user-facing settings. */
object PhysicalUnitConversions {
    // Length and velocity
    const val METERS_PER_YARD = 0.9144f
    const val YARDS_PER_METER = 1.0936133f
    const val CM_PER_INCH = 2.54f
    const val INCHES_PER_CM = 0.393700787f
    const val MPS_PER_FPS = 0.3048f
    const val FPS_PER_MPS = 3.2808399f
    fun convertYardsToMeters(yards: Float): Float = yards * METERS_PER_YARD
    fun convertMetersToYards(meters: Float): Float = meters / METERS_PER_YARD
    fun inchesToCm(inches: Float): Float = inches * CM_PER_INCH
    fun cmToInches(cm: Float): Float = cm / CM_PER_INCH
    fun inchesToMeters(inches: Float): Float = (inches * CM_PER_INCH) / 100f
    fun metersToInches(meters: Float): Float = (meters * 100f) / CM_PER_INCH
    fun fpsToMps(fps: Float): Float = fps * MPS_PER_FPS
    fun mpsToFps(mps: Float): Float = mps * FPS_PER_MPS

    // Mass
    const val GRAINS_PER_GRAM = 15.4323584f
    const val GRAMS_PER_GRAIN = 0.06479891f
    fun grainsToGrams(grains: Float): Float = grains * GRAMS_PER_GRAIN
    fun gramsToGrains(grams: Float): Float = grams * GRAINS_PER_GRAM
    fun celsiusToFahrenheit(celsius: Float): Float = (celsius * 9f / 5f) + 32f
    fun fahrenheitToCelsius(fahrenheit: Float): Float = (fahrenheit - 32f) * 5f / 9f

    // Pressure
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

    // Height
    const val FEET_PER_METER = 3.2808399f
    const val METERS_PER_FOOT = 0.3048f
    fun feetToMeters(feet: Float): Float = feet * METERS_PER_FOOT
    fun metersToFeet(meters: Float): Float = meters * FEET_PER_METER

    // Speed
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
