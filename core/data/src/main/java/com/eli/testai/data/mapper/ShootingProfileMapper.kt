package com.eli.testai.data.mapper

import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.data.entity.TargetAnalysisEntity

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
    distanceUnitName = distanceUnitName,
    velocityUnitName = velocityUnitName,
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
    distanceUnitName = distanceUnitName,
    velocityUnitName = velocityUnitName,
    notes = notes,
    imageUri = imageUri,
    isActive = isActive,
    isSession = false
)

