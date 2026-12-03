package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.repository.TargetRepository
import dev.zacsweers.metro.Inject

/**
 * Persists the current target analysis session to local storage.
 */
@Inject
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
