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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeShootingProfilesRepository : TargetRepository {
    val profilesFlow = MutableStateFlow<List<ShootingProfile>>(emptyList())
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = profilesFlow

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        profilesFlow.value = profilesFlow.value.filterNot { it.id == profile.id } + profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        profilesFlow.value = profilesFlow.value.filterNot { it.id == id }
        return Result.Success(Unit)
    }
}

class GetShootingProfilesUseCaseTest {

    private lateinit var repository: FakeShootingProfilesRepository
    private lateinit var useCase: GetShootingProfilesUseCase

    @Before
    fun setUp() {
        repository = FakeShootingProfilesRepository()
        useCase = GetShootingProfilesUseCase(repository)
    }

    @Test
    fun invoke_returns_stream_of_shooting_profiles() = runTest {
        val profile1 = ShootingProfile(
            id = "id-1",
            title = "Profile 1",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle 1",
            bulletGrain = "55",
            velocityFps = "3000"
        )
        val profile2 = ShootingProfile(
            id = "id-2",
            title = "Profile 2",
            distanceYards = 200f,
            caliberName = ".308 Win",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle 2",
            bulletGrain = "168",
            velocityFps = "2650"
        )

        useCase().test {
            assertTrue(awaitItem().isEmpty())

            repository.profilesFlow.value = listOf(profile1, profile2)
            val updatedList = awaitItem()
            assertEquals(2, updatedList.size)
            assertEquals("Profile 1", updatedList[0].title)
            assertEquals("Profile 2", updatedList[1].title)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
