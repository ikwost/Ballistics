package com.eli.ballisticspec.data.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry

@Entity(tableName = "sectors")
data class SectorEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sortOrder: Int,
    val createdAtEpochMillis: Long
)

@Entity(
    tableName = "stages",
    foreignKeys = [
        ForeignKey(
            entity = SectorEntity::class,
            parentColumns = ["id"],
            childColumns = ["sectorId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sectorId")]
)
data class StageEntity(
    @PrimaryKey val id: String,
    val sectorId: String,
    val name: String,
    val timeLimitSeconds: Int,
    val description: String,
    val sortOrder: Int
)

@Entity(
    tableName = "target_cards",
    foreignKeys = [
        ForeignKey(
            entity = StageEntity::class,
            parentColumns = ["id"],
            childColumns = ["stageId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("stageId")]
)
data class TargetCardEntity(
    @PrimaryKey val id: String,
    val stageId: String,
    val profileId: String?,
    val cardName: String
)

@Entity(
    tableName = "target_entries",
    foreignKeys = [
        ForeignKey(
            entity = TargetCardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("cardId")]
)
data class TargetEntryEntity(
    @PrimaryKey val id: String,
    val cardId: String,
    val label: String,
    val distanceMeters: Float,
    val inclinationDegrees: Float,
    val azimuthDegrees: Float,
    val windSpeedMps: Float?,
    val windDirectionClock: Float?,
    val targetWidthCm: Float,
    val targetHeightCm: Float,
    val targetShape: String,
    val sortOrder: Int
)

data class TargetCardWithEntriesRelation(
    @Embedded val card: TargetCardEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "cardId"
    )
    val entries: List<TargetEntryEntity>
) {
    fun toDomain(): TargetCardWithEntries = TargetCardWithEntries(
        card = card.toDomain(),
        entries = entries.map { it.toDomain() }
    )
}

data class StageWithCardsRelation(
    @Embedded val stage: StageEntity,
    @Relation(
        entity = TargetCardEntity::class,
        parentColumn = "id",
        entityColumn = "stageId"
    )
    val cards: List<TargetCardWithEntriesRelation>
) {
    fun toDomain(): StageWithCards = StageWithCards(
        stage = stage.toDomain(),
        cards = cards.map { it.toDomain() }
    )
}

data class SectorWithStagesRelation(
    @Embedded val sector: SectorEntity,
    @Relation(
        entity = StageEntity::class,
        parentColumn = "id",
        entityColumn = "sectorId"
    )
    val stages: List<StageWithCardsRelation>
) {
    fun toDomain(): SectorWithStages = SectorWithStages(
        sector = sector.toDomain(),
        stages = stages.map { it.toDomain() }
    )
}

// Mappers
fun SectorEntity.toDomain(): Sector = Sector(
    id = id,
    name = name,
    sortOrder = sortOrder,
    createdAtEpochMillis = createdAtEpochMillis
)

fun Sector.toEntity(): SectorEntity = SectorEntity(
    id = id,
    name = name,
    sortOrder = sortOrder,
    createdAtEpochMillis = createdAtEpochMillis
)

fun StageEntity.toDomain(): Stage = Stage(
    id = id,
    sectorId = sectorId,
    name = name,
    timeLimitSeconds = timeLimitSeconds,
    description = description,
    sortOrder = sortOrder
)

fun Stage.toEntity(): StageEntity = StageEntity(
    id = id,
    sectorId = sectorId,
    name = name,
    timeLimitSeconds = timeLimitSeconds,
    description = description,
    sortOrder = sortOrder
)

fun TargetCardEntity.toDomain(): TargetCard = TargetCard(
    id = id,
    stageId = stageId,
    profileId = profileId,
    cardName = cardName
)

fun TargetCard.toEntity(): TargetCardEntity = TargetCardEntity(
    id = id,
    stageId = stageId,
    profileId = profileId,
    cardName = cardName
)

fun TargetEntryEntity.toDomain(): TargetEntry = TargetEntry(
    id = id,
    cardId = cardId,
    label = label,
    distanceMeters = distanceMeters,
    inclinationDegrees = inclinationDegrees,
    azimuthDegrees = azimuthDegrees,
    windSpeedMps = windSpeedMps,
    windDirectionClock = windDirectionClock,
    targetWidthCm = targetWidthCm,
    targetHeightCm = targetHeightCm,
    targetShape = targetShape,
    sortOrder = sortOrder
)

fun TargetEntry.toEntity(): TargetEntryEntity = TargetEntryEntity(
    id = id,
    cardId = cardId,
    label = label,
    distanceMeters = distanceMeters,
    inclinationDegrees = inclinationDegrees,
    azimuthDegrees = azimuthDegrees,
    windSpeedMps = windSpeedMps,
    windDirectionClock = windDirectionClock,
    targetWidthCm = targetWidthCm,
    targetHeightCm = targetHeightCm,
    targetShape = targetShape,
    sortOrder = sortOrder
)
