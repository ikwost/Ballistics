package com.eli.ballisticspec.domain.repository

import com.eli.ballisticspec.core.model.TargetCalibration
import kotlinx.coroutines.flow.StateFlow

/**
 * Single Source of Truth for live target session parameters across the application.
 * Manages in-memory thread-safe calibration and session state shared across features.
 */
interface ActiveSessionRepository {
    /**
     * Observable hot StateFlow stream of the active session calibration.
     */
    val activeCalibration: StateFlow<TargetCalibration>

    /**
     * Atomically sets the active session calibration to a specific instance.
     */
    fun updateCalibration(calibration: TargetCalibration)

    /**
     * Atomically transforms the active session calibration using an updater function.
     */
    fun updateCalibration(transform: (TargetCalibration) -> TargetCalibration)

    /**
     * Resets the active session calibration back to factory default parameters.
     */
    fun resetCalibration()
}
