package com.eli.testai.domain.usecase

import com.eli.testai.core.designsystem.ui.favorites.ProfileInput
import com.eli.testai.core.designsystem.ui.favorites.ProfileSaveError
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class TestSaveTargetRepository : TargetRepository {
    val items = mutableListOf<ShootingProfile>()
    private val flow = MutableStateFlow<List<ShootingProfile>>(emptyList())
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flow

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        items.removeAll { it.id == profile.id }
        items.add(profile)
        flow.value = items.toList()
        _activeProfile.value = profile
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
        if (_activeProfile.value?.id == id) {
            _activeProfile.value = null
        }
        return Result.Success(Unit)
    }
}

class SaveFavoriteProfileUseCaseTest {

    private lateinit var repository: TestSaveTargetRepository
    private lateinit var useCase: SaveFavoriteProfileUseCase

    @Before
    fun setUp() {
        repository = TestSaveTargetRepository()
        useCase = SaveFavoriteProfileUseCase(repository)
    }

    @Test
    fun saveProfile_succeeds_for_valid_input() = runTest {
        val input = ProfileInput(
            title = "Precision 6.5 Creedmoor",
            distanceYards = 300f,
            caliberName = "6.5 Creedmoor",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Tikka T3x",
            bulletGrain = "140",
            velocityFps = "2710",
            ballisticCoefficient = 0.535f,
            zeroDistanceYards = 100f
        )

        val result = useCase(input)
        assertTrue(result is Result.Success)
        assertEquals(1, repository.items.size)
        assertEquals("Precision 6.5 Creedmoor", repository.items[0].title)
        assertTrue(repository.items[0].isActive)
    }

    @Test
    fun saveProfile_fails_on_empty_title() = runTest {
        val input = ProfileInput(
            title = "   ",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle",
            bulletGrain = "55",
            velocityFps = "3000"
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.EmptyTitle, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_duplicate_title_case_insensitive() = runTest {
        useCase(
            ProfileInput(
                title = "Alpha Rifle",
                distanceYards = 100f,
                caliberName = ".223 Rem",
                unitSymbol = "INCHES",
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Alpha",
                bulletGrain = "55",
                velocityFps = "3000"
            )
        )

        val duplicateResult = useCase(
            ProfileInput(
                title = "alpha rifle",
                distanceYards = 200f,
                caliberName = ".308 Win",
                unitSymbol = "INCHES",
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Alpha 2",
                bulletGrain = "168",
                velocityFps = "2650"
            )
        )

        assertTrue(duplicateResult is Result.Error)
        assertEquals(ProfileSaveError.DuplicateTitle, (duplicateResult as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_out_of_range_velocity() = runTest {
        val input = ProfileInput(
            title = "Hyper Velocity Test",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Test Rifle",
            bulletGrain = "55",
            velocityFps = "99999" // Out of 100..5000 range
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.InvalidVelocity, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_invalid_ballistic_coefficient() = runTest {
        val input = ProfileInput(
            title = "Invalid BC Test",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Test Rifle",
            bulletGrain = "55",
            velocityFps = "3000",
            ballisticCoefficient = 5.0f // Out of 0.01..1.50 range
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.InvalidBallisticCoefficient, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_invalid_bullet_grain() = runTest {
        val input = ProfileInput(
            title = "Invalid Grain Test",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Test Rifle",
            bulletGrain = "9999", // Out of 1..1000 range
            velocityFps = "3000"
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.InvalidGrain, (result as Result.Error).error)
    }
}

