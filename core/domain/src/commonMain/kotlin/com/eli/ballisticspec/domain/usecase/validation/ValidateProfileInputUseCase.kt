package com.eli.ballisticspec.domain.usecase.validation

import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.ProfileValidationError
import com.eli.ballisticspec.core.model.VelocityUnit
import dev.zacsweers.metro.Inject

data class ProfileValidationResult(
    val titleError: ProfileValidationError? = null,
    val grainError: ProfileValidationError? = null,
    val bcError: ProfileValidationError? = null,
    val velocityError: ProfileValidationError? = null,
    val distanceError: ProfileValidationError? = null,
    val zeroDistanceError: ProfileValidationError? = null,
    val notesError: ProfileValidationError? = null,
    val zeroTemperatureError: ProfileValidationError? = null,
    val zeroPressureError: ProfileValidationError? = null,
    val zeroHumidityError: ProfileValidationError? = null,
    val zeroPowderTempError: ProfileValidationError? = null,
    val zeroLookAngleError: ProfileValidationError? = null,
    val zeroAzimuthError: ProfileValidationError? = null,
    val zeroCrosswindError: ProfileValidationError? = null,
    val zeroOffsetElevationError: ProfileValidationError? = null,
    val zeroOffsetWindageError: ProfileValidationError? = null,
    val barrelTwistError: ProfileValidationError? = null,
    val bulletLengthError: ProfileValidationError? = null,
    val ssfElevationError: ProfileValidationError? = null,
    val ssfWindageError: ProfileValidationError? = null,
    val zeroHeightError: ProfileValidationError? = null,
    val zeroOffsetError: ProfileValidationError? = null
) {
    val isValid: Boolean
        get() = titleError == null &&
                grainError == null &&
                bcError == null &&
                velocityError == null &&
                distanceError == null &&
                zeroDistanceError == null &&
                notesError == null &&
                zeroTemperatureError == null &&
                zeroPressureError == null &&
                zeroHumidityError == null &&
                zeroPowderTempError == null &&
                zeroLookAngleError == null &&
                zeroAzimuthError == null &&
                zeroCrosswindError == null &&
                zeroOffsetElevationError == null &&
                zeroOffsetWindageError == null &&
                barrelTwistError == null &&
                bulletLengthError == null &&
                ssfElevationError == null &&
                ssfWindageError == null &&
                zeroHeightError == null &&
                zeroOffsetError == null
}

/**
 * Domain Use Case encapsulating form input validation for shooting profiles.
 */
@Inject
class ValidateProfileInputUseCase () {

    internal fun validateMvTempTable(table: List<com.eli.ballisticspec.core.model.MvTempNode>): Boolean =
        com.eli.ballisticspec.domain.util.isMvTempTableValid(table)

    fun validateTitle(title: String): ProfileValidationError? {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> ProfileValidationError.EMPTY_TITLE
            else -> null
        }
    }

    fun validateGrain(grainStr: String): ProfileValidationError? {
        if (grainStr.isBlank()) return null
        val value = grainStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_GRAIN
        return if (value in 1f..1000f) null else ProfileValidationError.INVALID_GRAIN
    }

    fun validateBc(bcStr: String): ProfileValidationError? {
        val value = bcStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_BC
        return if (value in 0.001f..1.500f) null else ProfileValidationError.INVALID_BC
    }

    fun validateVelocity(velocityStr: String, unit: VelocityUnit): ProfileValidationError? =
        validateVelocity(velocityStr, unit == VelocityUnit.METERS_PER_SECOND)

    fun validateVelocity(velocityStr: String, isMps: Boolean): ProfileValidationError? {
        val value = velocityStr.toFloatOrNull() ?: return if (isMps) ProfileValidationError.INVALID_VELOCITY_MPS else ProfileValidationError.INVALID_VELOCITY_FPS
        return if (isMps) {
            if (value in 30f..1524f) null else ProfileValidationError.INVALID_VELOCITY_MPS
        } else {
            if (value in 100f..5000f) null else ProfileValidationError.INVALID_VELOCITY_FPS
        }
    }

    fun validateDistance(distStr: String, unit: DistanceUnit): ProfileValidationError? {
        val value = distStr.toFloatOrNull() ?: return if (unit == DistanceUnit.METERS) ProfileValidationError.INVALID_DISTANCE_METERS else ProfileValidationError.INVALID_DISTANCE_YARDS
        return if (unit == DistanceUnit.METERS) {
            if (value in 1f..2743f) null else ProfileValidationError.INVALID_DISTANCE_METERS
        } else {
            if (value in 1f..3000f) null else ProfileValidationError.INVALID_DISTANCE_YARDS
        }
    }

    fun validateZeroDistance(zeroDistStr: String, unit: DistanceUnit): ProfileValidationError? {
        val value = zeroDistStr.toFloatOrNull() ?: return if (unit == DistanceUnit.METERS) ProfileValidationError.INVALID_ZERO_DISTANCE_METERS else ProfileValidationError.INVALID_ZERO_DISTANCE_YARDS
        return if (unit == DistanceUnit.METERS) {
            if (value in 1f..2743f) null else ProfileValidationError.INVALID_ZERO_DISTANCE_METERS
        } else {
            if (value in 1f..3000f) null else ProfileValidationError.INVALID_ZERO_DISTANCE_YARDS
        }
    }

    fun validateNotes(notes: String): ProfileValidationError? {
        return if (notes.length > 300) ProfileValidationError.NOTES_TOO_LONG else null
    }

    fun validateZeroTemperature(tempStr: String): ProfileValidationError? {
        val value = tempStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_TEMPERATURE
        return if (value in -50f..60f) null else ProfileValidationError.INVALID_ZERO_TEMPERATURE
    }

    fun validateZeroPressure(pressStr: String): ProfileValidationError? {
        val value = pressStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_PRESSURE
        return if (value in 300f..1100f) null else ProfileValidationError.INVALID_ZERO_PRESSURE
    }

    fun validateZeroHumidity(humStr: String): ProfileValidationError? {
        val value = humStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_HUMIDITY
        return if (value in 0f..100f) null else ProfileValidationError.INVALID_ZERO_HUMIDITY
    }

    fun validateZeroPowderTemp(powderStr: String): ProfileValidationError? {
        val value = powderStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_POWDER_TEMP
        return if (value in -50f..70f) null else ProfileValidationError.INVALID_ZERO_POWDER_TEMP
    }

    fun validateZeroLookAngle(angleStr: String): ProfileValidationError? {
        val value = angleStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_LOOK_ANGLE
        return if (value in -85f..85f) null else ProfileValidationError.INVALID_ZERO_LOOK_ANGLE
    }

    fun validateZeroAzimuth(azStr: String): ProfileValidationError? {
        val value = azStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_AZIMUTH
        return if (value in 0f..360f) null else ProfileValidationError.INVALID_ZERO_AZIMUTH
    }

    fun validateZeroCrosswind(windStr: String): ProfileValidationError? {
        val value = windStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_CROSSWIND
        return if (value in -45f..45f) null else ProfileValidationError.INVALID_ZERO_CROSSWIND
    }

    fun validateZeroOffsetElevation(offsetStr: String): ProfileValidationError? {
        val value = offsetStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_OFFSET_ELEVATION
        return if (value in -100f..100f) null else ProfileValidationError.INVALID_ZERO_OFFSET_ELEVATION
    }

    fun validateZeroOffsetWindage(offsetStr: String): ProfileValidationError? {
        val value = offsetStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_OFFSET_WINDAGE
        return if (value in -100f..100f) null else ProfileValidationError.INVALID_ZERO_OFFSET_WINDAGE
    }

    fun validateBarrelTwist(twistStr: String): ProfileValidationError? {
        val value = twistStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_BARREL_TWIST
        return if (value in 5.0f..35.0f) null else ProfileValidationError.INVALID_BARREL_TWIST
    }

    fun validateBulletLength(lengthStr: String): ProfileValidationError? {
        val value = lengthStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_BULLET_LENGTH
        return if (value in 0.20f..3.00f) null else ProfileValidationError.INVALID_BULLET_LENGTH
    }

    fun validateSsfElevation(ssfStr: String): ProfileValidationError? {
        val value = ssfStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_SSF_ELEVATION
        return if (value in 0.5000f..1.5000f) null else ProfileValidationError.INVALID_SSF_ELEVATION
    }

    fun validateSsfWindage(ssfStr: String): ProfileValidationError? {
        val value = ssfStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_SSF_WINDAGE
        return if (value in 0.5000f..1.5000f) null else ProfileValidationError.INVALID_SSF_WINDAGE
    }

    fun validateZeroHeight(heightStr: String): ProfileValidationError? {
        val value = heightStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_HEIGHT
        return if (value in 0.0f..100.0f) null else ProfileValidationError.INVALID_ZERO_HEIGHT
    }

    fun validateZeroOffset(offsetStr: String): ProfileValidationError? {
        val value = offsetStr.toFloatOrNull() ?: return ProfileValidationError.INVALID_ZERO_OFFSET
        return if (value in 0.0f..100.0f) null else ProfileValidationError.INVALID_ZERO_OFFSET
    }

    operator fun invoke(
        title: String,
        grain: String,
        bc: String,
        velocity: String,
        isMps: Boolean,
        distance: String,
        distanceUnit: DistanceUnit,
        zeroDistance: String,
        notes: String = "",
        zeroTemperature: String = "15.0",
        zeroPressure: String = "1013.25",
        zeroHumidity: String = "50",
        zeroPowderTemp: String = "15.0",
        zeroLookAngle: String = "0.0",
        zeroAzimuth: String = "0.0",
        zeroCrosswind: String = "0.0",
        zeroOffsetElevation: String = "0.0",
        zeroOffsetWindage: String = "0.0",
        barrelTwist: String = "8.0",
        bulletLength: String = "0.85",
        ssfElevation: String = "1.0000",
        ssfWindage: String = "1.0000",
        zeroHeight: String = "0.0",
        zeroOffset: String = "0.0"
    ): ProfileValidationResult {
        return ProfileValidationResult(
            titleError = validateTitle(title),
            grainError = validateGrain(grain),
            bcError = validateBc(bc),
            velocityError = validateVelocity(velocity, isMps),
            distanceError = validateDistance(distance, distanceUnit),
            zeroDistanceError = validateZeroDistance(zeroDistance, distanceUnit),
            notesError = validateNotes(notes),
            zeroTemperatureError = validateZeroTemperature(zeroTemperature),
            zeroPressureError = validateZeroPressure(zeroPressure),
            zeroHumidityError = validateZeroHumidity(zeroHumidity),
            zeroPowderTempError = validateZeroPowderTemp(zeroPowderTemp),
            zeroLookAngleError = validateZeroLookAngle(zeroLookAngle),
            zeroAzimuthError = validateZeroAzimuth(zeroAzimuth),
            zeroCrosswindError = validateZeroCrosswind(zeroCrosswind),
            zeroOffsetElevationError = validateZeroOffsetElevation(zeroOffsetElevation),
            zeroOffsetWindageError = validateZeroOffsetWindage(zeroOffsetWindage),
            barrelTwistError = validateBarrelTwist(barrelTwist),
            bulletLengthError = validateBulletLength(bulletLength),
            ssfElevationError = validateSsfElevation(ssfElevation),
            ssfWindageError = validateSsfWindage(ssfWindage),
            zeroHeightError = validateZeroHeight(zeroHeight),
            zeroOffsetError = validateZeroOffset(zeroOffset)
        )
    }
}
