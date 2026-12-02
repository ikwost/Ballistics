package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.BallisticError
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BallisticTrajectoryResult
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.util.BallisticTrajectoryMath
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
/**
 * Domain Use Case to calculate full exterior ballistic trajectory data.
 * Executes on DefaultDispatcher to guarantee main-safe performance.
 */
class CalculateBallisticTrajectoryUseCase (
    private val defaultDispatcher: CoroutineDispatcher
) {
    suspend operator fun invoke(
        params: BallisticTrajectoryParams
    ): Result<BallisticTrajectoryResult, BallisticError> = withContext(defaultDispatcher) {
        try {
            val result = BallisticTrajectoryMath.calculateTrajectory(params)
            Result.Success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(BallisticError.CalculationFailed)
        }
    }
}
