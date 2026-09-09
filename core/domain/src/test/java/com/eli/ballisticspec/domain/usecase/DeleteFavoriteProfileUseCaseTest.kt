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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class TestDeleteTargetRepository : TargetRepository {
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

private class FakeDeleteUserSettingsRepository : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
    private val _settings = MutableStateFlow(com.eli.ballisticspec.core.model.UserSettings())
    override val userSettings: Flow<com.eli.ballisticspec.core.model.UserSettings> = _settings
    override suspend fun updateSettings(transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings) {
        _settings.value = transform(_settings.value)
    }
    override suspend fun resetToDefaults() {
        _settings.value = com.eli.ballisticspec.core.model.UserSettings()
    }
}

class DeleteFavoriteProfileUseCaseTest {

    private lateinit var repository: TestDeleteTargetRepository
    private lateinit var selectActiveProfileUseCase: SelectActiveProfileUseCase
    private lateinit var useCase: DeleteFavoriteProfileUseCase

    @Before
    fun setUp() {
        repository = TestDeleteTargetRepository()
        val userSettingsRepo = FakeDeleteUserSettingsRepository()
        val activeSessionRepo = com.eli.ballisticspec.domain.test.FakeActiveSessionRepository()
        selectActiveProfileUseCase = SelectActiveProfileUseCase(repository, userSettingsRepo, activeSessionRepo)
        useCase = DeleteFavoriteProfileUseCase(repository, selectActiveProfileUseCase)
    }

    @Test
    fun deleteProfile_active_profile_falls_back_to_most_recent_remaining() = runTest {
        val profile1 = ShootingProfile(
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
        val profile2 = ShootingProfile(
            id = "id-2",
            title = "Profile 2",
            distanceYards = 200f,
            caliberName = ".308 Win",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle 2",
            bulletGrain = "168",
            velocityFps = "2650",
            timestampEpochMillis = 2000L
        )

        repository.saveShootingProfile(profile1)
        repository.saveShootingProfile(profile2) // profile2 becomes active

        assertEquals("id-2", repository.activeProfile.first()?.id)

        // Delete active profile2
        val result = useCase("id-2")
        assertTrue(result is Result.Success)

        // Active profile should automatically switch to profile1
        assertEquals("id-1", repository.activeProfile.first()?.id)
        assertEquals(1, repository.items.size)
    }

    @Test
    fun deleteProfile_last_profile_clears_active_profile() = runTest {
        val profile = ShootingProfile(
            id = "id-1",
            title = "Only Profile",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Rifle 1",
            bulletGrain = "55",
            velocityFps = "3000"
        )

        repository.saveShootingProfile(profile)
        assertEquals("id-1", repository.activeProfile.first()?.id)

        useCase("id-1")
        assertNull(repository.activeProfile.first())
        assertTrue(repository.items.isEmpty())
    }
}
