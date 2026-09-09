package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.domain.repository.ActiveSessionRepository

class ResetActiveCalibrationUseCase(
    private val repository: ActiveSessionRepository
) {
    operator fun invoke() {
        repository.resetCalibration()
    }
}
