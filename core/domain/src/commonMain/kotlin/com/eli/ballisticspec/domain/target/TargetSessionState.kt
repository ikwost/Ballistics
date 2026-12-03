package com.eli.ballisticspec.domain.target

import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TargetMetadata
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.util.ShotGroupDomainFactory

/**
 * Pure, immutable session state and transition contract for Target Analysis photo,
 * aspect ratio, calibration, and shot group management shared across Android state holders
 * and iOS TCA `@Reducer` features.
 */
data class TargetSessionState(
    val targetImageUri: String? = null,
    val imageRotationDegrees: Float = 0f,
    val aspectRatio: Float = 1.0f,
    val calibration: TargetCalibration = defaultCalibration(),
    val groups: List<ShotGroup> = listOf(ShotGroupDomainFactory.createInitialGroup())
) {
    fun withImageAspectRatio(newAspectRatio: Float): TargetSessionState {
        if (newAspectRatio < MIN_ASPECT_RATIO || !newAspectRatio.isFinite() || aspectRatio == newAspectRatio) {
            return this
        }
        return copy(aspectRatio = newAspectRatio)
    }

    fun withTargetImageUri(uriString: String?): TargetSessionState =
        if (targetImageUri != uriString) {
            withResetCalibration().copy(
                targetImageUri = uriString,
                imageRotationDegrees = 0f,
                aspectRatio = 1.0f
            )
        } else {
            copy(
                targetImageUri = uriString,
                imageRotationDegrees = 0f
            )
        }

    fun withClearedTargetImage(): TargetSessionState =
        withResetCalibration().copy(
            targetImageUri = null,
            imageRotationDegrees = 0f,
            aspectRatio = 1.0f
        )

    fun withPromotedTargetImageCopy(uriString: String): TargetSessionState =
        copy(targetImageUri = uriString)

    fun withResetCalibration(): TargetSessionState =
        copy(
            calibration = resetCalibrationGeometry(calibration),
            groups = listOf(ShotGroupDomainFactory.createInitialGroup())
        )

    companion object {
        const val MIN_ASPECT_RATIO = 0.005f

        fun resetCalibrationGeometry(existingCalibration: TargetCalibration): TargetCalibration =
            existingCalibration.copy(
                referenceP1 = null,
                referenceP2 = null,
                aimPoint = null
            )

        fun defaultCalibration(): TargetCalibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            caliber = CaliberPreset.CAL_223_REM,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            metadata = TargetMetadata()
        )
    }
}
