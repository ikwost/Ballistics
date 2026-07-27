package com.eli.testai.data.entity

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
    val timestampEpochMillis: Long
)
