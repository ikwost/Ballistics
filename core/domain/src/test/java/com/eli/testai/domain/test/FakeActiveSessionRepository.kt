package com.eli.testai.domain.test

import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.domain.repository.ActiveSessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FakeActiveSessionRepository(
    initialCalibration: TargetCalibration = TargetCalibration()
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
        _activeCalibration.value = TargetCalibration()
    }
}
