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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class TestGetTargetRepository : TargetRepository {
    val items = mutableListOf<ShootingProfile>()
    private val flow = MutableStateFlow<List<ShootingProfile>>(emptyList())
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: Flow<ShootingProfile?> = _activeProfile.asStateFlow()

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flow

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        items.removeAll { it.id == profile.id }
        items.add(profile)
        flow.value = items.toList()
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
        items.removeAll { it.id == id }
        flow.value = items.toList()
        return Result.Success(Unit)
    }
}

class GetFavoritesUseCaseTest {

    private lateinit var repository: TestGetTargetRepository
    private lateinit var useCase: GetFavoritesUseCase

    @Before
    fun setUp() {
        repository = TestGetTargetRepository()
        useCase = GetFavoritesUseCase(repository)
    }

    @Test
    fun getProfiles_places_active_profile_first_and_sorts_by_timestamp_descending() = runTest {
        val p1 = ShootingProfile(
            id = "id-1",
            title = "Profile 1",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle 1",
            bulletGrain = "55",
            velocityFps = "3000",
            timestampEpochMillis = 1000L
        )
        val p2 = ShootingProfile(
            id = "id-2",
            title = "Profile 2",
            distanceYards = 200f,
            caliberName = ".308 Win",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle 2",
            bulletGrain = "168",
            velocityFps = "2650",
            timestampEpochMillis = 3000L
        )
        val p3 = ShootingProfile(
            id = "id-3",
            title = "Profile 3",
            distanceYards = 300f,
            caliberName = "6.5 Creedmoor",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle 3",
            bulletGrain = "140",
            velocityFps = "2700",
            timestampEpochMillis = 2000L
        )

        repository.saveShootingProfile(p1)
        repository.saveShootingProfile(p2)
        repository.saveShootingProfile(p3)

        // Set p1 as active
        repository.setActiveShootingProfile(p1)

        val resultList = useCase().first()

        assertEquals(3, resultList.size)
        // Active p1 should be first
        assertEquals("id-1", resultList[0].id)
        // Remaining should be ordered by timestamp descending (p2 timestamp 3000, then p3 timestamp 2000)
        assertEquals("id-2", resultList[1].id)
        assertEquals("id-3", resultList[2].id)
    }
}
