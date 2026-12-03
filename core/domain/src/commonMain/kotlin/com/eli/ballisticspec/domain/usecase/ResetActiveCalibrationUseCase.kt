package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import dev.zacsweers.metro.Inject

@Inject
class ResetActiveCalibrationUseCase(
    private val repository: ActiveSessionRepository
) {
    operator fun invoke() {
        repository.resetCalibration()
    }
}
