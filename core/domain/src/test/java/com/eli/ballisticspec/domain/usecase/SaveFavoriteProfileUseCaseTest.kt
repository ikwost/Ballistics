package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.ProfileInput
import com.eli.ballisticspec.core.model.ProfileSaveError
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

private class FakeTestUserSettingsRepository : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
    private val _settings = MutableStateFlow(com.eli.ballisticspec.core.model.UserSettings())
    override val userSettings: Flow<com.eli.ballisticspec.core.model.UserSettings> = _settings
    override suspend fun updateSettings(transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings) {
        _settings.value = transform(_settings.value)
    }
    override suspend fun resetToDefaults() {
        _settings.value = com.eli.ballisticspec.core.model.UserSettings()
    }
}

class SaveFavoriteProfileUseCaseTest {

    private lateinit var repository: TestSaveTargetRepository
    private lateinit var selectActiveProfileUseCase: SelectActiveProfileUseCase
    private lateinit var useCase: SaveFavoriteProfileUseCase

    @Before
    fun setUp() {
        repository = TestSaveTargetRepository()
        val userSettingsRepo = FakeTestUserSettingsRepository()
        val activeSessionRepo = com.eli.ballisticspec.domain.test.FakeActiveSessionRepository()
        selectActiveProfileUseCase = SelectActiveProfileUseCase(repository, userSettingsRepo, activeSessionRepo)
        useCase = SaveFavoriteProfileUseCase(repository, selectActiveProfileUseCase)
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

    @Test
    fun saveProfile_succeeds_for_metric_velocity_under_100mps() = runTest {
        val input = ProfileInput(
            title = "Subsonic 300 BLK",
            distanceYards = 100f,
            caliberName = ".300 BLK",
            unitSymbol = "cm",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Remington 700",
            bulletGrain = "220",
            velocityFps = "300", // 300 m/s is valid metric velocity (< 1000 fps if misconstrued as FPS, but valid MPS)
            velocityUnitName = com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name,
            distanceUnitName = com.eli.ballisticspec.core.model.DistanceUnit.METERS.name
        )

        val result = useCase(input)
        assertTrue(result is Result.Success)
    }

    @Test
    fun saveProfile_fails_on_metric_velocity_out_of_bounds() = runTest {
        val input = ProfileInput(
            title = "Too Slow Metric",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "cm",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Test Rifle",
            bulletGrain = "55",
            velocityFps = "20", // Below 30 m/s
            velocityUnitName = com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND.name,
            distanceUnitName = com.eli.ballisticspec.core.model.DistanceUnit.METERS.name
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.InvalidVelocity, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_notes_too_long() = runTest {
        val input = ProfileInput(
            title = "Long Notes Test",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Test Rifle",
            bulletGrain = "55",
            velocityFps = "3000",
            notes = "A".repeat(301)
        )

        val result = useCase(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.NotesTooLong, (result as Result.Error).error)
    }
}



