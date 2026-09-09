package com.eli.ballisticspec.ui.favorites

import androidx.annotation.StringRes
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.ProfileSaveError

@get:StringRes
val ProfileSaveError.messageResId: Int
    get() = when (this) {
        ProfileSaveError.EmptyTitle -> R.string.err_profile_name_empty
        ProfileSaveError.DuplicateTitle -> R.string.err_profile_name_exists
        ProfileSaveError.InvalidVelocity -> R.string.err_invalid_velocity
        ProfileSaveError.InvalidBallisticCoefficient -> R.string.err_invalid_bc
        ProfileSaveError.InvalidDistance -> R.string.err_invalid_distance
        ProfileSaveError.InvalidZeroDistance -> R.string.err_invalid_zero_distance_yards
        ProfileSaveError.InvalidGrain -> R.string.err_invalid_grain
        ProfileSaveError.NotesTooLong -> R.string.err_notes_too_long
        ProfileSaveError.DatabaseError -> R.string.err_profile_save_failed
    }
