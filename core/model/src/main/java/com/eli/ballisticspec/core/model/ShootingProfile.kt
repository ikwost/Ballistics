package com.eli.ballisticspec.core.model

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
    val velocityUnitName: String = VelocityUnit.FEET_PER_SECOND.name,
    val notes: String = "",
    val imageUri: String? = null,
    val isActive: Boolean = false,
    val timestampEpochMillis: Long = System.currentTimeMillis(),
    val dragModelName: String = "G1",
    val powderTempSensitivityFpsPerF: Float = 0.0f,
    val zeroTemperatureCelsius: Float = 15.0f,
    val zeroPressureHpa: Float = 1013.25f,
    val barrelTwistInches: Float = 10.0f,
    val bulletLengthInches: Float = 1.25f,
    val trueClickValueRatio: Float = 1.000f,
    val defaultReticleId: String = "mil_dot"
)

val ShootingProfile.velocityUnit: VelocityUnit
    get() = VelocityUnit.fromValue(velocityUnitName)

val ShootingProfile.velocityMps: Float?
    get() {
        val num = velocityFps.toFloatOrNull() ?: return null
        return if (velocityUnit == VelocityUnit.METERS_PER_SECOND) num else UnitConverterUtil.fpsToMps(num)
    }

val ShootingProfile.velocityInFps: Float?
    get() {
        val num = velocityFps.toFloatOrNull() ?: return null
        return if (velocityUnit == VelocityUnit.FEET_PER_SECOND) num else UnitConverterUtil.mpsToFps(num)
    }

val ShootingProfile.unitPreferences: UnitPreferences
    get() = UnitPreferences(
        scaleUnit = MeasurementUnit.fromValue(unitSymbol),
        distanceUnit = DistanceUnit.fromValue(distanceUnitName),
        turretIncrement = TurretIncrement.fromString(turretIncrementName),
        velocityUnit = velocityUnit
    )

val ShootingProfile.unitSystem: MeasurementUnitSystem
    get() = unitPreferences.systemPreset

val ShootingProfile.dragModel: DragModel
    get() = runCatching { DragModel.valueOf(dragModelName) }.getOrDefault(DragModel.G1)


