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
    ProfileValidationError.INVALID_ZERO_TEMPERATURE -> R.string.err_invalid_zero_temperature
    ProfileValidationError.INVALID_ZERO_PRESSURE -> R.string.err_invalid_zero_pressure
    ProfileValidationError.INVALID_ZERO_HUMIDITY -> R.string.err_invalid_zero_humidity
    ProfileValidationError.INVALID_ZERO_POWDER_TEMP -> R.string.err_invalid_zero_powder_temp
    ProfileValidationError.INVALID_ZERO_LOOK_ANGLE -> R.string.err_invalid_zero_look_angle
    ProfileValidationError.INVALID_ZERO_AZIMUTH -> R.string.err_invalid_zero_azimuth
    ProfileValidationError.INVALID_ZERO_CROSSWIND -> R.string.err_invalid_zero_crosswind
    ProfileValidationError.INVALID_ZERO_OFFSET_ELEVATION -> R.string.err_invalid_zero_offset_elevation
    ProfileValidationError.INVALID_ZERO_OFFSET_WINDAGE -> R.string.err_invalid_zero_offset_windage
    ProfileValidationError.INVALID_BARREL_TWIST -> R.string.err_invalid_barrel_twist
    ProfileValidationError.INVALID_BULLET_LENGTH -> R.string.err_invalid_bullet_length
    ProfileValidationError.INVALID_SSF_ELEVATION -> R.string.err_invalid_ssf_elevation
    ProfileValidationError.INVALID_SSF_WINDAGE -> R.string.err_invalid_ssf_windage
    ProfileValidationError.INVALID_ZERO_HEIGHT -> R.string.err_invalid_zero_height
    ProfileValidationError.INVALID_ZERO_OFFSET -> R.string.err_invalid_zero_offset
}
