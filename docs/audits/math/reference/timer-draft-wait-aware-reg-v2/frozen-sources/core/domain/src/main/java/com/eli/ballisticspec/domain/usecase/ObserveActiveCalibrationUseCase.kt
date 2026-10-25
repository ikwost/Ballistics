package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveActiveCalibrationUseCase(
    private val repository: ActiveSessionRepository
) {
    operator fun invoke(): StateFlow<TargetCalibration> = repository.activeCalibration
}
