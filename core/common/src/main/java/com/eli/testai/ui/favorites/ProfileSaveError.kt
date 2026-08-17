package com.eli.testai.ui.favorites

import androidx.annotation.StringRes
import com.eli.testai.core.common.R
/**
 * Sealed interface representing type-safe domain error results when saving a target profile.
 */
sealed interface ProfileSaveError {
    @get:StringRes
    val messageResId: Int

    data object EmptyTitle : ProfileSaveError {
        override val messageResId: Int = R.string.err_profile_name_empty
    }

    data object DuplicateTitle : ProfileSaveError {
        override val messageResId: Int = R.string.err_profile_name_exists
    }

    data object InvalidVelocity : ProfileSaveError {
        override val messageResId: Int = R.string.err_invalid_velocity
    }

    data object InvalidBallisticCoefficient : ProfileSaveError {
        override val messageResId: Int = R.string.err_invalid_bc
    }

    data object InvalidDistance : ProfileSaveError {
        override val messageResId: Int = R.string.err_invalid_distance
    }

    data object InvalidZeroDistance : ProfileSaveError {
        override val messageResId: Int = R.string.err_invalid_zero_distance_yards
    }

    data object InvalidGrain : ProfileSaveError {
        override val messageResId: Int = R.string.err_invalid_grain
    }

    data object DatabaseError : ProfileSaveError {
        override val messageResId: Int = R.string.err_profile_save_failed
    }
}
