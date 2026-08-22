package com.eli.testai.domain.usecase

import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.domain.repository.ActiveSessionRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveActiveCalibrationUseCase(
    private val repository: ActiveSessionRepository
) {
    operator fun invoke(): StateFlow<TargetCalibration> = repository.activeCalibration
}
