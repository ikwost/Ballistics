package com.eli.testai.core.model

/**
 * Domain model representing a saved shooting profile (firearm, optic mounting, ammunition, and target distance setup).
 * Cleanly decoupled from Room entity database annotations and target analysis session stats.
 */
data class ShootingProfile(
    val id: String,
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
    val notes: String = "",
    val imageUri: String? = null,
    val isActive: Boolean = false,
    val timestampEpochMillis: Long = System.currentTimeMillis()
)

val ShootingProfile.unitSystem: MeasurementUnitSystem
    get() {
        val distUnit = DistanceUnit.fromValue(distanceUnitName)
        val scaleUnit = MeasurementUnit.fromValue(unitSymbol)
        return if (distUnit == DistanceUnit.METERS || scaleUnit == MeasurementUnit.CENTIMETERS) {
            MeasurementUnitSystem.METRIC
        } else {
            MeasurementUnitSystem.IMPERIAL
        }
    }
