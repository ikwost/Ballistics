package com.eli.ballisticspec.core.model

/**
 * Data holder encapsulating all input parameters for creating or updating a Target Analysis Profile.
 */
data class ProfileInput(
    val id: String? = null,
    val title: String,
    val distanceYards: Float,
    val caliberName: String,
    val unitSymbol: String,
    val turretIncrementName: String,
    val rifleName: String,
    val bulletGrain: String,
    val velocityFps: String,
    val gunTypeName: String = "AR15",
    val riserHeightInches: Float = 0.0f,
    val zeroDistanceYards: Float = 100.0f,
    val ballisticCoefficient: Float = 0.243f,
    val distanceUnitName: String = DistanceUnit.YARDS.name,
    val velocityUnitName: String = VelocityUnit.FEET_PER_SECOND.name,
    val notes: String = "",
    val imageUri: String? = null,
    val zeroRelativeHumidityPercent: Float = 50.0f,
    val zeroPowderTempCelsius: Float = 15.0f,
    val zeroLookAngleDegrees: Float = 0.0f,
    val zeroAzimuthDegrees: Float = 0.0f,
    val zeroLatitudeDegrees: Float = 0.0f,
    val zeroCrosswindMps: Float = 0.0f,
    val zeroOffsetElevationMeters: Float = 0.0f,
    val zeroOffsetWindageMeters: Float = 0.0f,
    val zeroingLevelName: String = "SIMPLE",
    val zeroTemperatureCelsius: Float = 15.0f,
    val zeroPressureHpa: Float = 1013.25f
)
