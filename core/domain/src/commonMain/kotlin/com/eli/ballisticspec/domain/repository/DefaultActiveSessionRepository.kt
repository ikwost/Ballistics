package com.eli.ballisticspec.domain.repository

import com.eli.ballisticspec.core.model.TargetCalibration
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Thread-safe in-memory implementation of [ActiveSessionRepository] using StateFlow with atomic CAS updates.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class DefaultActiveSessionRepository(
    initialCalibration: TargetCalibration = TargetCalibration(
        referenceP1 = null,
        referenceP2 = null
    )
) : ActiveSessionRepository {

    private val _activeCalibration = MutableStateFlow(initialCalibration)
    override val activeCalibration: StateFlow<TargetCalibration> = _activeCalibration.asStateFlow()

    override fun updateCalibration(calibration: TargetCalibration) {
        _activeCalibration.value = calibration
    }

    override fun updateCalibration(transform: (TargetCalibration) -> TargetCalibration) {
        _activeCalibration.update(transform)
    }

    override fun resetCalibration() {
        _activeCalibration.value = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null
        )
    }
}
