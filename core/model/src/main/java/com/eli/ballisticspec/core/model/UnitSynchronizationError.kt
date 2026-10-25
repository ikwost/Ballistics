package com.eli.ballisticspec.core.model

/** The boundary that prevented completion; earlier stores may already contain the change. */
enum class UnitSynchronizationError {
    READ_FAILED,
    INVALID_VELOCITY_CONVERSION,
    CALIBRATION_UPDATE_FAILED,
    PROFILE_WRITE_FAILED,
    SETTINGS_WRITE_FAILED
}
