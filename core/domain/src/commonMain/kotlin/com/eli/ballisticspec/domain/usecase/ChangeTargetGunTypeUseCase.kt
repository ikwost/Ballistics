package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.TargetCalibration
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case to apply GunTypePreset defaults to target calibration.
 * Resets caliber to gun type default, turret increment to gun type default, and riser height to 0.0 inches.
 */
@Inject
class ChangeTargetGunTypeUseCase {

    operator fun invoke(
        currentCalibration: TargetCalibration,
        newGunType: GunTypePreset
    ): TargetCalibration {
        return currentCalibration.copy(
            gunType = newGunType,
            caliber = newGunType.defaultCaliber,
            turretIncrement = newGunType.defaultTurret,
            riserHeightInches = 0.0f
        )
    }
}
