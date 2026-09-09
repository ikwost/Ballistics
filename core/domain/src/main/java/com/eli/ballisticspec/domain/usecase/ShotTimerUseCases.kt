package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import kotlinx.coroutines.flow.Flow

class ObserveShotTimerSessionsUseCase(private val repository: ShotTimerRepository) {
    operator fun invoke(): Flow<List<ShotTimerSession>> = repository.getSessionsStream()
}

class GetShotTimerSessionByIdUseCase(private val repository: ShotTimerRepository) {
    operator fun invoke(id: String): Flow<ShotTimerSession?> = repository.getSessionByIdStream(id)
}

class SaveShotTimerSessionUseCase(private val repository: ShotTimerRepository) {
    suspend operator fun invoke(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
        repository.saveSession(session)
}

class DeleteShotTimerSessionUseCase(private val repository: ShotTimerRepository) {
    suspend operator fun invoke(sessionId: String): Result<Unit, DataError.LocalDatabase> =
        repository.deleteSession(sessionId)
}

class SaveShotTimerDraftUseCase(private val repository: ShotTimerRepository) {
    suspend operator fun invoke(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> =
        repository.saveDraft(session)
}

class ObserveLatestShotTimerDraftUseCase(private val repository: ShotTimerRepository) {
    operator fun invoke(): Flow<ShotTimerSession?> = repository.getLatestDraftStream()
}

class ClearShotTimerDraftUseCase(private val repository: ShotTimerRepository) {
    suspend operator fun invoke(): Result<Unit, DataError.LocalDatabase> =
        repository.clearDraft()
}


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
