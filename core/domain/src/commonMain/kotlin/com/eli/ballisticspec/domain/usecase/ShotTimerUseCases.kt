package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import dev.zacsweers.metro.Inject

@Inject
class ObserveShotTimerSessionsUseCase(private val repository: ShotTimerRepository) {
    operator fun invoke(): Flow<List<ShotTimerSession>> = repository.getSessionsStream()
}

@Inject
class GetShotTimerSessionByIdUseCase(private val repository: ShotTimerRepository) {
    operator fun invoke(id: String): Flow<ShotTimerSession?> = repository.getSessionByIdStream(id)
}

@Inject
class SaveShotTimerSessionUseCase(private val repository: ShotTimerRepository) {
    private val ownership = ShotTimerDraftOwnership.forRepository(repository)
    suspend operator fun invoke(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
        ownership.saveSession { repository.saveSession(session) }
}

@Inject
class DeleteShotTimerSessionUseCase(private val repository: ShotTimerRepository) {
    suspend operator fun invoke(sessionId: String): Result<Unit, DataError.LocalDatabase> =
        repository.deleteSession(sessionId)
}

@Inject
class SaveShotTimerDraftUseCase(private val repository: ShotTimerRepository) {
    val ownership = ShotTimerDraftOwnership.forRepository(repository)
    suspend operator fun invoke(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
        saveOwned(ownership.currentOwner(), session)

    suspend fun saveOwned(owner: ShotTimerDraftOwnership.Owner, session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
        ownership.saveDraft(owner, session) { repository.saveDraft(session) }
}

@Inject
class ObserveLatestShotTimerDraftUseCase(private val repository: ShotTimerRepository) {
    val ownership = ShotTimerDraftOwnership.forRepository(repository)
    operator fun invoke(): Flow<ShotTimerSession?> =
        ownership.observeRestorable(repository.getLatestDraftStream())
            .map { draft -> draft?.takeIf { it.shots.isNotEmpty() } }
}

@Inject
class ClearShotTimerDraftUseCase(private val repository: ShotTimerRepository) {
    private val ownership = ShotTimerDraftOwnership.forRepository(repository)
    suspend operator fun invoke(): Result<Unit, DataError.LocalDatabase> =
        ownership.clear { repository.clearDraft() }

    suspend fun clearIfOwned(owner: ShotTimerDraftOwnership.Owner): Result<Unit, DataError.LocalDatabase>? =
        ownership.clearIfOwned(owner) { repository.clearDraft() }
}


@Inject
class CalculateShotSplitsUseCase {
    data class SplitMetrics(
        val totalTimeMs: Long,
        val firstShotMs: Long,
        val avgSplitMs: Long,
        val bestSplitMs: Long,
        val worstSplitMs: Long
    )

    fun calculate(shots: List<ShotRecord>): SplitMetrics {
        if (shots.isEmpty()) return SplitMetrics(0L, 0L, 0L, 0L, 0L)
        val firstShot = shots.first().absoluteTimeMillis
        val totalTime = shots.last().absoluteTimeMillis
        val splits = if (shots.size > 1) shots.drop(1).map { it.splitTimeMillis } else emptyList()
        val avgSplit = if (splits.isNotEmpty()) splits.average().toLong() else 0L
        val bestSplit = splits.minOrNull() ?: 0L
        val worstSplit = splits.maxOrNull() ?: 0L
        return SplitMetrics(totalTime, firstShot, avgSplit, bestSplit, worstSplit)
    }
}
