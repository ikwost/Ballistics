package com.eli.ballisticspec.core.model

/**
 * Pure domain error model for profile saving failures.
 */
sealed interface ProfileSaveError {
    data object EmptyTitle : ProfileSaveError
    data object DuplicateTitle : ProfileSaveError
    data object InvalidVelocity : ProfileSaveError
    data object InvalidBallisticCoefficient : ProfileSaveError
    data object InvalidDistance : ProfileSaveError
    data object InvalidZeroDistance : ProfileSaveError
    data object InvalidGrain : ProfileSaveError
    data object NotesTooLong : ProfileSaveError
    data object DatabaseError : ProfileSaveError
}
