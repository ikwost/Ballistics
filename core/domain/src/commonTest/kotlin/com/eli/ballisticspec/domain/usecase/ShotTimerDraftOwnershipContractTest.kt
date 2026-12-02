package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

private class StubShotTimerRepository : ShotTimerRepository {
    override fun getSessionsStream(): Flow<List<ShotTimerSession>> = emptyFlow()
    override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> = emptyFlow()
    override fun getLatestDraftStream(): Flow<ShotTimerSession?> = emptyFlow()
    override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
}

class ShotTimerDraftOwnershipContractTest {
    @Test
    fun registryAssociatesOneOwnershipPerRepositoryInstance() {
        val repoA = StubShotTimerRepository()
        val repoB = StubShotTimerRepository()

        assertSame(ShotTimerDraftOwnership.forRepository(repoA), ShotTimerDraftOwnership.forRepository(repoA))
        assertNotSame(ShotTimerDraftOwnership.forRepository(repoA), ShotTimerDraftOwnership.forRepository(repoB))
    }

    @Test
    fun invalidateRevokesPriorOwnerAndBlocksLateRestoration() {
        val ownership = ShotTimerDraftOwnership.forRepository(StubShotTimerRepository())
        val initialOwner = ownership.currentOwner()
        var ranForCurrent = 0
        ownership.ifCurrent(initialOwner) { ranForCurrent++ }
        assertEquals(1, ranForCurrent)

        val draft = ShotTimerSession(
            id = "draft-1",
            title = "Draft",
            timestampEpochMillis = 1L,
            totalTimeMillis = 1000L,
            shotCount = 1,
            firstShotMillis = 1000L,
            averageSplitMillis = 0L,
            bestSplitMillis = 0L,
            worstSplitMillis = 0L,
            isDraft = true
        )
        var restored = 0
        ownership.restoreIfAllowed(draft) { restored++ }
        assertEquals(1, restored)

        val nextOwner = ownership.invalidate()
        assertNotSame(initialOwner, nextOwner)

        ownership.ifCurrent(initialOwner) { ranForCurrent++ }
        assertEquals(1, ranForCurrent)

        ownership.restoreIfAllowed(draft) { restored++ }
        assertEquals(1, restored)

        ownership.ifCurrent(nextOwner) { ranForCurrent++ }
        assertEquals(2, ranForCurrent)
    }

    @Test
    fun defaultActiveSessionRepositoryUpdatesAndResetsCalibrationState() {
        val repo = DefaultActiveSessionRepository()
        assertNull(repo.activeCalibration.value.referenceP1)
        assertNull(repo.activeCalibration.value.referenceP2)

        val updated = TargetCalibration(
            referenceP1 = PointF(1f, 2f),
            referenceP2 = PointF(3f, 4f),
            unit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            distanceValue = 250f
        )
        repo.updateCalibration(updated)
        assertEquals(updated, repo.activeCalibration.value)

        repo.updateCalibration { current -> current.copy(distanceValue = 400f) }
        assertEquals(400f, repo.activeCalibration.value.distanceValue)

        repo.resetCalibration()
        assertNull(repo.activeCalibration.value.referenceP1)
        assertNull(repo.activeCalibration.value.referenceP2)
        assertTrue(repo.activeCalibration.value.distanceValue == 100.0f)
    }
}
