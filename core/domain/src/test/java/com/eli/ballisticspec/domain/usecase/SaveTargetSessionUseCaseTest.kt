package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeSaveSessionTargetRepository : TargetRepository {
    var savedCalibration: TargetCalibration? = null
    var savedResult: ShotGroupResult? = null
    var savedGroups: List<ShotGroup>? = null
    var shouldReturnError = false

    override val activeProfile: StateFlow<ShootingProfile?> = MutableStateFlow(null)

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {}

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> =
        Result.Success(Unit)

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        if (shouldReturnError) {
            return Result.Error(DataError.LocalDatabase.DISK_FULL)
        }
        savedCalibration = calibration
        savedResult = activeResult
        savedGroups = groups
        return Result.Success(Unit)
    }

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> =
        Result.Success(Unit)
}

class SaveTargetSessionUseCaseTest {

    private lateinit var repository: FakeSaveSessionTargetRepository
    private lateinit var useCase: SaveTargetSessionUseCase

    @Before
    fun setUp() {
        repository = FakeSaveSessionTargetRepository()
        useCase = SaveTargetSessionUseCase(repository)
    }

    @Test
    fun invoke_delegates_parameters_and_returns_success() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(100f, 100f),
            referenceP2 = PointF(200f, 100f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES
        )
        val result = ShotGroupResult(
            extremeSpreadInches = 1.25f,
            extremeSpreadMOA = 1.19f,
            extremeSpreadMIL = 0.35f,
            meanPointOfImpactXInches = 0.2f,
            meanPointOfImpactYInches = -0.3f,
            elevationOffsetMOA = 0.5f,
            windageOffsetMOA = -0.25f,
            elevationClicks = 2,
            windageClicks = -1,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            shotCount = 3,
            furthestShotIndexA = 0,
            furthestShotIndexB = 1
        )
        val groups = listOf(
            ShotGroup(
                id = "group-1",
                name = "Group 1",
                colorHex = 0xFF00FF66,
                impacts = kotlinx.collections.immutable.persistentListOf(BulletImpact("1", PointF(150f, 150f)))
            )
        )

        val saveResult = useCase(calibration, result, groups)

        assertTrue(saveResult is Result.Success)
        assertEquals(calibration, repository.savedCalibration)
        assertEquals(result, repository.savedResult)
        assertEquals(groups, repository.savedGroups)
    }

    @Test
    fun invoke_returns_error_when_repository_fails() = runTest {
        repository.shouldReturnError = true
        val calibration = TargetCalibration(referenceP1 = null, referenceP2 = null)

        val saveResult = useCase(calibration, null, emptyList())

        assertTrue(saveResult is Result.Error)
        assertEquals(DataError.LocalDatabase.DISK_FULL, (saveResult as Result.Error).error)
    }
}
