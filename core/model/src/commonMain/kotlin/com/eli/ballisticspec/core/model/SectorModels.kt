package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Sector(
    val id: String,
    val name: String,
    val sortOrder: Int = 0,
    val createdAtEpochMillis: Long = portableCurrentTimeMillis()
)

@Serializable
data class Stage(
    val id: String,
    val sectorId: String,
    val name: String,
    val timeLimitSeconds: Int = 90,
    val description: String = "",
    val sortOrder: Int = 0
)

@Serializable
data class TargetCard(
    val id: String,
    val stageId: String,
    val profileId: String? = null,
    val cardName: String = "DOPE Card"
)

@Serializable
data class TargetEntry(
    val id: String,
    val cardId: String,
    val label: String,
    val distanceMeters: Float,
    val inclinationDegrees: Float = 0f,
    val azimuthDegrees: Float = 0f,
    val windSpeedMps: Float? = null,
    val windDirectionClock: Float? = null,
    val targetWidthCm: Float = 30f,
    val targetHeightCm: Float = 30f,
    val targetShape: String = "CIRCLE",
    val sortOrder: Int = 0
)

@Serializable
data class TargetCardWithEntries(
    val card: TargetCard,
    val entries: List<TargetEntry>
)

@Serializable
data class StageWithCards(
    val stage: Stage,
    val cards: List<TargetCardWithEntries>
)

@Serializable
data class SectorWithStages(
    val sector: Sector,
    val stages: List<StageWithCards>
)
