package com.eli.testai.domain.usecase

import com.eli.testai.core.model.BallisticTrajectoryParams
import com.eli.testai.core.model.BallisticTrajectoryResult
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn

/**
 * Encapsulated domain model containing active profile and calculated trajectory result.
 */
data class BallisticDomainData(
    val activeProfile: ShootingProfile? = null,
    val trajectoryResult: BallisticTrajectoryResult? = null
)

/**
 * Composite UseCase combining the active profile stream with dynamic trajectory calculation.
 * Combines [ObserveActiveProfileUseCase] and [CalculateBallisticTrajectoryUseCase].
 */
class ObserveBallisticTrajectoryDataUseCase(
    private val observeActiveProfileUseCase: ObserveActiveProfileUseCase,
    private val calculateBallisticTrajectoryUseCase: CalculateBallisticTrajectoryUseCase,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    operator fun invoke(paramsFlow: Flow<BallisticTrajectoryParams>): Flow<BallisticDomainData> {
        return combine(
            observeActiveProfileUseCase(),
            paramsFlow.distinctUntilChanged()
        ) { profile, params ->
            val result = calculateBallisticTrajectoryUseCase(params)
            BallisticDomainData(
                activeProfile = profile,
                trajectoryResult = (result as? Result.Success)?.data
            )
        }
        .flowOn(defaultDispatcher)
    }
}
