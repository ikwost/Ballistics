package com.eli.ballisticspec.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "target_analyses")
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
    val defaultReticleId: String = "mil_dot"
)
