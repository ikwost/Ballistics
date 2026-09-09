package com.eli.ballisticspec.ui.favorites

import androidx.annotation.StringRes
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.ProfileValidationError

@StringRes
fun ProfileValidationError?.asStringRes(): Int? = when (this) {
    null -> null
    ProfileValidationError.EMPTY_TITLE -> R.string.err_profile_name_empty
    ProfileValidationError.INVALID_GRAIN -> R.string.err_invalid_grain
    ProfileValidationError.INVALID_BC -> R.string.err_invalid_bc
    ProfileValidationError.INVALID_VELOCITY_FPS -> R.string.err_invalid_velocity
    ProfileValidationError.INVALID_VELOCITY_MPS -> R.string.err_invalid_velocity_mps
    ProfileValidationError.INVALID_DISTANCE_METERS -> R.string.err_invalid_distance_meters
    ProfileValidationError.INVALID_DISTANCE_YARDS -> R.string.err_invalid_distance
    ProfileValidationError.INVALID_ZERO_DISTANCE_METERS -> R.string.err_invalid_zero_distance_meters
    ProfileValidationError.INVALID_ZERO_DISTANCE_YARDS -> R.string.err_invalid_zero_distance_yards
    ProfileValidationError.NOTES_TOO_LONG -> R.string.err_notes_too_long
}
