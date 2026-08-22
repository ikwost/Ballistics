package com.eli.testai.domain.usecase

import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.domain.repository.ActiveSessionRepository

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
