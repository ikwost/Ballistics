package com.eli.testai.domain.usecase

import com.eli.testai.domain.repository.ActiveSessionRepository

class ResetActiveCalibrationUseCase(
    private val repository: ActiveSessionRepository
) {
    operator fun invoke() {
        repository.resetCalibration()
    }
}
