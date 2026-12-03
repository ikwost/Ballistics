package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import dev.zacsweers.metro.Inject

@Inject
class UpdateActiveCalibrationUseCase(
    private val repository: ActiveSessionRepository
) {
    operator fun invoke(calibration: TargetCalibration) {
        repository.updateCalibration(calibration)
    }

    operator fun invoke(transform: (TargetCalibration) -> TargetCalibration) {
        repository.updateCalibration(transform)
    }
}
