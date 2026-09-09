package com.eli.ballisticspec.domain.mapper

import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit

/**
 * Maps properties from a [ShootingProfile] onto a [TargetCalibration], preserving any existing reference points.
 */
fun ShootingProfile.applyToCalibration(current: TargetCalibration): TargetCalibration {
    val matchedGunType = GunTypePreset.fromValue(gunTypeName)
    val matchedCaliber = CaliberPreset.fromValue(caliberName)
    val matchedTurret = TurretIncrement.fromString(turretIncrementName)
    val matchedUnit = MeasurementUnit.fromValue(unitSymbol)
    val matchedDistanceUnit = DistanceUnit.fromValue(distanceUnitName)
    val matchedVelocityUnit = VelocityUnit.fromValue(velocityUnitName)

    return current.copy(
        gunType = matchedGunType,
        caliber = matchedCaliber,
        turretIncrement = matchedTurret,
        unit = matchedUnit,
        distanceUnit = matchedDistanceUnit,
        velocityUnit = matchedVelocityUnit,
        distanceValue = distanceYards,
        zeroDistanceValue = zeroDistanceYards,
        riserHeightInches = riserHeightInches,
        metadata = current.metadata.copy(
            rifleName = title,
            bulletGrain = bulletGrain,
            velocityFps = velocityFps,
            ballisticCoefficient = ballisticCoefficient,
            weatherNotes = notes
        )
    )
}

/**
 * Maps unit, distance unit, and fallback turret increment from [UserSettings] onto a [TargetCalibration].
 * If [hasActiveProfile] is true, preserves rifle-specific turret clicks.
 */
fun UserSettings.applyToCalibration(current: TargetCalibration, hasActiveProfile: Boolean = false): TargetCalibration {
    return if (hasActiveProfile) {
        current.copy(
            unit = scaleUnit,
            distanceUnit = distanceUnit,
            velocityUnit = velocityUnit
        )
    } else {
        current.copy(
            unit = scaleUnit,
            distanceUnit = distanceUnit,
            turretIncrement = turretIncrement,
            velocityUnit = velocityUnit
        )
    }
}
