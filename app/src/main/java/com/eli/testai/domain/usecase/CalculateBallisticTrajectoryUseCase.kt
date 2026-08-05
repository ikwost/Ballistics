package com.eli.testai.domain.usecase

import com.eli.testai.di.DefaultDispatcher
import com.eli.testai.domain.model.BallisticError
import com.eli.testai.domain.model.BallisticTrajectoryParams
import com.eli.testai.domain.model.BallisticTrajectoryResult
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.util.BallisticTrajectoryMath
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Domain Use Case to calculate full exterior ballistic trajectory data.
 * Executes on DefaultDispatcher to guarantee main-safe performance.
 */
class CalculateBallisticTrajectoryUseCase @Inject constructor(
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher
) {
    suspend operator fun invoke(
        params: BallisticTrajectoryParams
    ): Result<BallisticTrajectoryResult, BallisticError> = withContext(defaultDispatcher) {
        try {
            val result = BallisticTrajectoryMath.calculateTrajectory(params)
            Result.Success(result)
        } catch (e: Exception) {
            Result.Error(BallisticError.CalculationFailed)
        }
    }
}
