package com.eli.ballisticspec.domain.usecase.validation

import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.ProfileValidationError

data class ProfileValidationResult(
    val titleError: ProfileValidationError? = null,
    val grainError: ProfileValidationError? = null,
    val bcError: ProfileValidationError? = null,
    val velocityError: ProfileValidationError? = null,
    val distanceError: ProfileValidationError? = null,
    val zeroDistanceError: ProfileValidationError? = null,
    val notesError: ProfileValidationError? = null
) {
    val isValid: Boolean
        get() = titleError == null &&
                grainError == null &&
                bcError == null &&
                velocityError == null &&
                distanceError == null &&
                zeroDistanceError == null &&
                notesError == null
}

/**
 * Domain Use Case encapsulating form input validation for shooting profiles.
 */
class ValidateProfileInputUseCase () {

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

    operator fun invoke(
        title: String,
        grain: String,
        bc: String,
        velocity: String,
        isMps: Boolean,
        distance: String,
        distanceUnit: DistanceUnit,
        zeroDistance: String,
        notes: String
    ): ProfileValidationResult {
        return ProfileValidationResult(
            titleError = validateTitle(title),
            grainError = validateGrain(grain),
            bcError = validateBc(bc),
            velocityError = validateVelocity(velocity, isMps),
            distanceError = validateDistance(distance, distanceUnit),
            zeroDistanceError = validateZeroDistance(zeroDistance, distanceUnit),
            notesError = validateNotes(notes)
        )
    }
}
