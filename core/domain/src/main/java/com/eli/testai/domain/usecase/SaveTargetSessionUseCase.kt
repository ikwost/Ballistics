package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.repository.TargetRepository

/**
 * Persists the current target analysis session to local storage.
 */
class SaveTargetSessionUseCase(
    private val repository: TargetRepository
) {
    suspend operator fun invoke(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        return repository.saveTargetSession(calibration, activeResult, groups)
    }
}
