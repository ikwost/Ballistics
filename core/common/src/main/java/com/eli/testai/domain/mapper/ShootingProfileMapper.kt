package com.eli.testai.domain.mapper

import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.domain.model.ShootingProfile

fun TargetAnalysisEntity.toShootingProfile(): ShootingProfile = ShootingProfile(
    id = id,
    title = title,
    distanceYards = distanceYards,
    caliberName = caliberName,
    unitSymbol = unitSymbol,
    turretIncrementName = turretIncrementName,
    rifleName = rifleName,
    bulletGrain = bulletGrain,
    velocityFps = velocityFps,
    gunTypeName = gunTypeName,
    riserHeightInches = riserHeightInches,
    zeroDistanceYards = zeroDistanceYards,
    ballisticCoefficient = ballisticCoefficient,
    notes = notes,
    imageUri = imageUri,
    isActive = isActive,
    timestampEpochMillis = timestampEpochMillis
)

fun ShootingProfile.toEntity(): TargetAnalysisEntity = TargetAnalysisEntity(
    id = id,
    title = title,
    distanceYards = distanceYards,
    caliberName = caliberName,
    unitSymbol = unitSymbol,
    turretIncrementName = turretIncrementName,
    rifleName = rifleName,
    bulletGrain = bulletGrain,
    velocityFps = velocityFps,
    groupCount = 0,
    totalShotCount = 0,
    extremeSpreadInches = 0f,
    extremeSpreadMOA = 0f,
    extremeSpreadMIL = 0f,
    timestampEpochMillis = timestampEpochMillis,
    gunTypeName = gunTypeName,
    riserHeightInches = riserHeightInches,
    zeroDistanceYards = zeroDistanceYards,
    ballisticCoefficient = ballisticCoefficient,
    notes = notes,
    imageUri = imageUri,
    isActive = isActive
)
