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

    private class FakeUserSettingsRepository : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
        private val _settings = MutableStateFlow(com.eli.ballisticspec.core.model.UserSettings())
        override val userSettings: Flow<com.eli.ballisticspec.core.model.UserSettings> = _settings
        override suspend fun updateSettings(transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings) {
            _settings.value = transform(_settings.value)
        }
        override suspend fun resetToDefaults() {
            _settings.value = com.eli.ballisticspec.core.model.UserSettings()
        }
        fun currentSettings() = _settings.value
    }

    @Test
    fun `invoke delegates setting active profile to repository, synchronizes user settings, and updates active calibration`() = runTest {
        val fakeRepo = FakeTargetRepository()
        val fakeSettingsRepo = FakeUserSettingsRepository()
        val fakeActiveSession = com.eli.ballisticspec.domain.test.FakeActiveSessionRepository()
        val useCase = SelectActiveProfileUseCase(fakeRepo, fakeSettingsRepo, fakeActiveSession)

        val profile = ShootingProfile(
            id = "profile-1",
            title = ".223 Remington",
            distanceYards = 100f,
            caliberName = "223_REM",
            unitSymbol = "cm",
            turretIncrementName = "MIL_TENTH",
            rifleName = "AR-15",
            bulletGrain = "55",
            velocityFps = "3200",
            distanceUnitName = "METERS",
            velocityUnitName = "METERS_PER_SECOND"
        )

        useCase(profile)

        assertEquals("profile-1", fakeRepo.activeProfile.value?.id)
        assertEquals(".223 Remington", fakeRepo.activeProfile.value?.title)
        assertEquals(com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC, fakeSettingsRepo.currentSettings().unitSystem)
        assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS, fakeSettingsRepo.currentSettings().scaleUnit)
        assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, fakeSettingsRepo.currentSettings().distanceUnit)
        assertEquals(com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND, fakeSettingsRepo.currentSettings().velocityUnit)

        // Verify active calibration is updated directly
        val cal = fakeActiveSession.activeCalibration.value
        assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS, cal.unit)
        assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, cal.distanceUnit)
        assertEquals(com.eli.ballisticspec.core.model.TurretIncrement.MIL_TENTH, cal.turretIncrement)
        assertEquals(com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND, cal.velocityUnit)
    }
}

