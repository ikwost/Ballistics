package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SelectActiveProfileUseCaseTest {

    private class FakeTargetRepository : TargetRepository {
        private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
        override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

        override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
            _activeProfile.value = profile
        }

        override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())

        override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
            return Result.Success(Unit)
        }

        override suspend fun saveTargetSession(
            calibration: TargetCalibration,
            activeResult: ShotGroupResult?,
            groups: List<ShotGroup>
        ): Result<Unit, DataError.LocalDatabase> {
            return Result.Success(Unit)
        }

        override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
            return Result.Success(Unit)
        }
    }

    @Test
    fun `invoke delegates setting active profile to repository`() = runTest {
        val fakeRepo = FakeTargetRepository()
        val useCase = SelectActiveProfileUseCase(fakeRepo)

        val profile = ShootingProfile(
            id = "profile-1",
            title = ".223 Remington",
            distanceYards = 100f,
            caliberName = "223_REM",
            unitSymbol = "yd",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "AR-15",
            bulletGrain = "55",
            velocityFps = "3200"
        )

        useCase(profile)

        assertEquals("profile-1", fakeRepo.activeProfile.value?.id)
        assertEquals(".223 Remington", fakeRepo.activeProfile.value?.title)
    }
}

