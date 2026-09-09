package com.eli.ballisticspec.domain.usecase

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

private class FakeGetProfileTargetRepository : TargetRepository {
    private val _profiles = MutableStateFlow<List<ShootingProfile>>(emptyList())
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    fun setProfiles(profiles: List<ShootingProfile>) {
        _profiles.value = profiles
    }

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = _profiles

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        _profiles.value = _profiles.value.filterNot { it.id == profile.id } + profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        _profiles.value = _profiles.value.filterNot { it.id == id }
        return Result.Success(Unit)
    }
}

class GetProfileByIdUseCaseTest {

    private lateinit var repository: FakeGetProfileTargetRepository
    private lateinit var useCase: GetProfileByIdUseCase

    @Before
    fun setUp() {
        repository = FakeGetProfileTargetRepository()
        useCase = GetProfileByIdUseCase(repository)
    }

    @Test
    fun invoke_returns_matching_profile_when_id_exists() = runTest {
        val profile1 = ShootingProfile(
            id = "id-1",
            title = "Hunting Rifle",
            distanceYards = 100f,
            caliberName = ".308 Win",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Remington 700",
            bulletGrain = "168",
            velocityFps = "2650"
        )
        val profile2 = ShootingProfile(
            id = "id-2",
            title = "AR-15 Precision",
            distanceYards = 200f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "BCM Recce",
            bulletGrain = "77",
            velocityFps = "2750"
        )
        repository.setProfiles(listOf(profile1, profile2))

        val result = useCase("id-2")
        assertEquals(profile2, result)
    }

    @Test
    fun invoke_returns_null_when_id_not_found() = runTest {
        val profile = ShootingProfile(
            id = "id-1",
            title = "Hunting Rifle",
            distanceYards = 100f,
            caliberName = ".308 Win",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Remington 700",
            bulletGrain = "168",
            velocityFps = "2650"
        )
        repository.setProfiles(listOf(profile))

        val result = useCase("non-existent-id")
        assertNull(result)
    }

    @Test
    fun invoke_returns_null_when_repository_is_empty() = runTest {
        val result = useCase("id-1")
        assertNull(result)
    }
}
