package com.eli.ballisticspec.data.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TimerOperatingMode

@Entity(
    tableName = "shot_timer_sessions",
    foreignKeys = [
        ForeignKey(
            entity = TargetAnalysisEntity::class,
            parentColumns = ["id"],
            childColumns = ["fkProfileId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TargetAnalysisEntity::class,
            parentColumns = ["id"],
            childColumns = ["fkTargetAnalysisId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["fkProfileId"]),
        Index(value = ["fkTargetAnalysisId"]),
        Index(value = ["timestampEpochMillis"])
    ]
)
data class ShotTimerSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val timestampEpochMillis: Long,
    val totalTimeMillis: Long,
    val shotCount: Int,
    val firstShotMillis: Long,
    val averageSplitMillis: Long,
    val bestSplitMillis: Long,
    val worstSplitMillis: Long,
    val parTimeMillis: Long?,
    val sensitivityThreshold: Float,
    val echoLockoutMs: Int,
    val rangeEnvironmentName: String,
    val operatingModeName: String,
    val drillPresetName: String = "FREE_PRACTICE",
    val fkProfileId: String?,
    val profileName: String?,
    val fkTargetAnalysisId: String?,
    val isDraft: Boolean = false,
    val notes: String,
    @ColumnInfo(defaultValue = "NULL")
    val stageTimeLimitMillis: Long? = null
)

@Entity(
    tableName = "shot_records",
    foreignKeys = [
        ForeignKey(
            entity = ShotTimerSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["sessionId"]),
        Index(value = ["shotNumber"])
    ]
)
data class ShotRecordEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val shotNumber: Int,
    val splitTimeMillis: Long,
    val absoluteTimeMillis: Long,
    val peakRms: Float,
    val isLate: Boolean = false,
    val deltaToParMillis: Long? = null
)

data class ShotTimerSessionWithShots(
    @Embedded val session: ShotTimerSessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val shots: List<ShotRecordEntity>
)

fun ShotRecordEntity.toShotRecord(): ShotRecord = ShotRecord(
    id = id,
    sessionId = sessionId,
    shotNumber = shotNumber,
    splitTimeMillis = splitTimeMillis,
    absoluteTimeMillis = absoluteTimeMillis,
    peakRms = peakRms,
    isLate = isLate,
    deltaToParMillis = deltaToParMillis
)

fun ShotRecord.toEntity(): ShotRecordEntity = ShotRecordEntity(
    id = id,
    sessionId = sessionId,
    shotNumber = shotNumber,
    splitTimeMillis = splitTimeMillis,
    absoluteTimeMillis = absoluteTimeMillis,
    peakRms = peakRms,
    isLate = isLate,
    deltaToParMillis = deltaToParMillis
)

fun ShotTimerSessionWithShots.toShotTimerSession(): ShotTimerSession = ShotTimerSession(
    id = session.id,
    title = session.title,
    timestampEpochMillis = session.timestampEpochMillis,
    totalTimeMillis = session.totalTimeMillis,
    shotCount = session.shotCount,
    firstShotMillis = session.firstShotMillis,
    averageSplitMillis = session.averageSplitMillis,
    bestSplitMillis = session.bestSplitMillis,
    worstSplitMillis = session.worstSplitMillis,
    parTimeMillis = session.parTimeMillis,
    sensitivityThreshold = session.sensitivityThreshold,
    echoLockoutMs = session.echoLockoutMs,
    rangeEnvironment = try {
        RangeEnvironment.valueOf(session.rangeEnvironmentName)
    } catch (_: Exception) {
        RangeEnvironment.OUTDOOR_FAST
    },
    operatingMode = try {
        TimerOperatingMode.valueOf(session.operatingModeName)
    } catch (_: Exception) {
        TimerOperatingMode.LIVE_FIRE
    },
    drillPreset = try {
        DrillPreset.valueOf(session.drillPresetName)
    } catch (_: Exception) {
        DrillPreset.FREE_PRACTICE
    },
    fkProfileId = session.fkProfileId,
    profileName = session.profileName,
    fkTargetAnalysisId = session.fkTargetAnalysisId,
    isDraft = session.isDraft,
    notes = session.notes,
    shots = shots.sortedBy { it.shotNumber }.map { it.toShotRecord() },
    stageTimeLimitMillis = session.stageTimeLimitMillis
)

fun ShotTimerSession.toEntity(): ShotTimerSessionEntity = ShotTimerSessionEntity(
    id = id,
    title = title,
    timestampEpochMillis = timestampEpochMillis,
    totalTimeMillis = totalTimeMillis,
    shotCount = shotCount,
    firstShotMillis = firstShotMillis,
    averageSplitMillis = averageSplitMillis,
    bestSplitMillis = bestSplitMillis,
    worstSplitMillis = worstSplitMillis,
    parTimeMillis = parTimeMillis,
    sensitivityThreshold = sensitivityThreshold,
    echoLockoutMs = echoLockoutMs,
    rangeEnvironmentName = rangeEnvironment.name,
    operatingModeName = operatingMode.name,
    drillPresetName = drillPreset.name,
    fkProfileId = fkProfileId,
    profileName = profileName,
    fkTargetAnalysisId = fkTargetAnalysisId,
    isDraft = isDraft,
    notes = notes,
    stageTimeLimitMillis = stageTimeLimitMillis
)
