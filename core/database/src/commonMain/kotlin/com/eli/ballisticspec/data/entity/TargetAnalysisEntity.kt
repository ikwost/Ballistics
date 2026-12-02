package com.eli.ballisticspec.data.entity

import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "target_analyses", indices = [Index(value = ["normalizedProfileTitle"], unique = true)])
data class TargetAnalysisEntity(
    @PrimaryKey val id: String,
    val title: String,
    val distanceYards: Float,
    val caliberName: String,
    val unitSymbol: String,
    val turretIncrementName: String,
    val rifleName: String,
    val bulletGrain: String,
    val velocityFps: String,
    val groupCount: Int,
    val totalShotCount: Int,
    val extremeSpreadInches: Float,
    val extremeSpreadMOA: Float,
    val extremeSpreadMIL: Float,
    val timestampEpochMillis: Long,
    val gunTypeName: String = "AR15",
    val riserHeightInches: Float = 0.0f,
    val zeroDistanceYards: Float = 100.0f,
    val ballisticCoefficient: Float = 0.243f,
    val distanceUnitName: String = "YARDS",
    val velocityUnitName: String = "FEET_PER_SECOND",
    val notes: String = "",
    val imageUri: String? = null,
    val isActive: Boolean = false,
    val isSession: Boolean = false,
    val dragModelName: String = "G1",
    val powderTempSensitivityFpsPerF: Float = 0.0f,
    val zeroTemperatureCelsius: Float = 15.0f,
    val zeroPressureHpa: Float = 1013.25f,
    val barrelTwistInches: Float = 10.0f,
    val bulletLengthInches: Float = 1.25f,
    val trueClickValueRatio: Float = 1.000f,
    val defaultReticleId: String = "mil_dot",
    val zeroRelativeHumidityPercent: Float = 50.0f,
    val zeroPowderTempCelsius: Float = 15.0f,
    val zeroLookAngleDegrees: Float = 0.0f,
    val zeroAzimuthDegrees: Float = 0.0f,
    val zeroLatitudeDegrees: Float = 0.0f,
    val zeroCrosswindMps: Float = 0.0f,
    val zeroOffsetElevationMeters: Float = 0.0f,
    val zeroOffsetWindageMeters: Float = 0.0f,
    val zeroingLevelName: String = "SIMPLE",
    val mvTempTableJson: String? = null,
    val isMvTempTableEnabled: Boolean = false,
    val twistDirectionName: String = "RIGHT_HAND",
    val zeroHeightInches: Float = 0.0f,
    val zeroHeightDirection: String = "UP",
    val zeroOffsetInches: Float = 0.0f,
    val zeroOffsetDirection: String = "RIGHT",
    val ssfElevation: Float = 1.0f,
    val ssfWindage: Float = 1.0f,
    @ColumnInfo(defaultValue = "NULL") val normalizedProfileTitle: String? = null
) {
    fun resolvedDistanceUnit(): com.eli.ballisticspec.core.model.DistanceUnit =
        if (isSession) com.eli.ballisticspec.core.model.DistanceUnit.YARDS
        else com.eli.ballisticspec.core.model.DistanceUnit.fromValue(distanceUnitName)

    fun resolvedVelocityUnit(): com.eli.ballisticspec.core.model.VelocityUnit =
        com.eli.ballisticspec.core.model.VelocityUnit.fromValue(velocityUnitName)

    fun distanceIn(targetUnit: com.eli.ballisticspec.core.model.DistanceUnit): Float =
        convertDistanceValue(distanceYards, resolvedDistanceUnit(), targetUnit)

    fun zeroDistanceIn(targetUnit: com.eli.ballisticspec.core.model.DistanceUnit): Float =
        convertDistanceValue(zeroDistanceYards, resolvedDistanceUnit(), targetUnit)

    private fun convertDistanceValue(
        value: Float,
        from: com.eli.ballisticspec.core.model.DistanceUnit,
        to: com.eli.ballisticspec.core.model.DistanceUnit
    ): Float = when {
        from == to -> value
        from == com.eli.ballisticspec.core.model.DistanceUnit.YARDS -> value * 0.9144f
        else -> value / 0.9144f
    }
}
