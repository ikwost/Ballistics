package com.eli.testai.domain.usecase.validation

import com.eli.testai.R
import com.eli.testai.domain.model.DistanceUnit
import javax.inject.Inject

data class ProfileValidationResult(
    val titleErrorResId: Int? = null,
    val grainErrorResId: Int? = null,
    val bcErrorResId: Int? = null,
    val velocityErrorResId: Int? = null,
    val distanceErrorResId: Int? = null,
    val zeroDistanceErrorResId: Int? = null,
    val notesErrorResId: Int? = null
) {
    val isValid: Boolean
        get() = titleErrorResId == null &&
                grainErrorResId == null &&
                bcErrorResId == null &&
                velocityErrorResId == null &&
                distanceErrorResId == null &&
                zeroDistanceErrorResId == null &&
                notesErrorResId == null
}

/**
 * Domain Use Case encapsulating form input validation for shooting profiles.
 */
class ValidateProfileInputUseCase @Inject constructor() {

    fun validateTitle(title: String): Int? {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> R.string.err_profile_name_empty
            else -> null
        }
    }

    fun validateGrain(grainStr: String): Int? {
        if (grainStr.isBlank()) return null
        val value = grainStr.toFloatOrNull() ?: return R.string.err_invalid_grain
        return if (value in 1f..1000f) null else R.string.err_invalid_grain
    }

    fun validateBc(bcStr: String): Int? {
        val value = bcStr.toFloatOrNull() ?: return R.string.err_invalid_bc
        return if (value in 0.001f..1.500f) null else R.string.err_invalid_bc
    }

    fun validateVelocity(velocityStr: String, isMps: Boolean): Int? {
        val value = velocityStr.toFloatOrNull() ?: return if (isMps) R.string.err_invalid_velocity_mps else R.string.err_invalid_velocity
        return if (isMps) {
            if (value in 30f..1524f) null else R.string.err_invalid_velocity_mps
        } else {
            if (value in 100f..5000f) null else R.string.err_invalid_velocity
        }
    }

    fun validateDistance(distStr: String, unit: DistanceUnit): Int? {
        val value = distStr.toFloatOrNull() ?: return if (unit == DistanceUnit.METERS) R.string.err_invalid_distance_meters else R.string.err_invalid_distance
        return if (unit == DistanceUnit.METERS) {
            if (value in 1f..2743f) null else R.string.err_invalid_distance_meters
        } else {
            if (value in 1f..3000f) null else R.string.err_invalid_distance
        }
    }

    fun validateZeroDistance(zeroDistStr: String, unit: DistanceUnit): Int? {
        val value = zeroDistStr.toFloatOrNull() ?: return if (unit == DistanceUnit.METERS) R.string.err_invalid_zero_distance_meters else R.string.err_invalid_zero_distance_yards
        return if (unit == DistanceUnit.METERS) {
            if (value in 1f..2743f) null else R.string.err_invalid_zero_distance_meters
        } else {
            if (value in 1f..3000f) null else R.string.err_invalid_zero_distance_yards
        }
    }

    fun validateNotes(notes: String): Int? {
        return if (notes.length > 300) R.string.err_notes_too_long else null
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
            titleErrorResId = validateTitle(title),
            grainErrorResId = validateGrain(grain),
            bcErrorResId = validateBc(bc),
            velocityErrorResId = validateVelocity(velocity, isMps),
            distanceErrorResId = validateDistance(distance, distanceUnit),
            zeroDistanceErrorResId = validateZeroDistance(zeroDistance, distanceUnit),
            notesErrorResId = validateNotes(notes)
        )
    }
}
