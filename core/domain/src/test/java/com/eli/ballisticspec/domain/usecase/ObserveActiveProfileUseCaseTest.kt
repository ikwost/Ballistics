package com.eli.ballisticspec.domain.usecase

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

private class FakeActiveProfileRepository : TargetRepository {
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        _activeProfile.value = profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        if (_activeProfile.value?.id == id) {
            _activeProfile.value = null
        }
        return Result.Success(Unit)
    }
}

class ObserveActiveProfileUseCaseTest {

    private lateinit var repository: FakeActiveProfileRepository
    private lateinit var useCase: ObserveActiveProfileUseCase

    @Before
    fun setUp() {
        repository = FakeActiveProfileRepository()
        useCase = ObserveActiveProfileUseCase(repository)
    }

    @Test
    fun invoke_observes_active_profile_flow() = runTest {
        val profile = ShootingProfile(
            id = "id-1",
            title = "Test Profile",
            distanceYards = 100f,
            caliberName = ".308 Win",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle",
            bulletGrain = "168",
            velocityFps = "2650"
        )

        useCase().test {
            assertNull(awaitItem())

            repository.setActiveShootingProfile(profile)
            val updated = awaitItem()
            assertEquals(profile, updated)

            repository.setActiveShootingProfile(null)
            assertNull(awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }
}
