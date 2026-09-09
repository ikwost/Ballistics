package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.test.FakeActiveSessionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class FakeTurretTargetRepository(
    val activeProfileFlow: MutableStateFlow<ShootingProfile?> = MutableStateFlow(null)
) : TargetRepository {
    override val activeProfile: StateFlow<ShootingProfile?> = activeProfileFlow

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        activeProfileFlow.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        activeProfileFlow.value = profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> =
        Result.Success(Unit)
}

private class FakeTurretUserSettingsRepository(
    val userSettingsFlow: MutableStateFlow<UserSettings> = MutableStateFlow(UserSettings())
) : UserSettingsRepository {
    override val userSettings: Flow<UserSettings> = userSettingsFlow

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        userSettingsFlow.value = transform(userSettingsFlow.value)
    }

    override suspend fun resetToDefaults() {
        userSettingsFlow.value = UserSettings()
    }
}

class ChangeTargetTurretIncrementUseCaseTest {

    private lateinit var activeSessionRepository: ActiveSessionRepository
    private lateinit var targetRepository: FakeTurretTargetRepository
    private lateinit var userSettingsRepository: FakeTurretUserSettingsRepository
    private lateinit var updateUnitPreferencesUseCase: UpdateUnitPreferencesUseCase
    private lateinit var useCase: ChangeTargetTurretIncrementUseCase

    @Before
    fun setUp() {
        activeSessionRepository = FakeActiveSessionRepository()
        targetRepository = FakeTurretTargetRepository()
        userSettingsRepository = FakeTurretUserSettingsRepository()
        updateUnitPreferencesUseCase = UpdateUnitPreferencesUseCase(
            userSettingsRepository = userSettingsRepository,
            activeSessionRepository = activeSessionRepository,
            targetRepository = targetRepository
        )
        useCase = ChangeTargetTurretIncrementUseCase(
            updateUnitPreferences = updateUnitPreferencesUseCase
        )
    }

    @Test
    fun `invoke with MIL_TENTH updates active calibration, active profile, and user settings`() = runTest {
        val profile = ShootingProfile(
            id = "p1",
            title = "Test Rifle",
            distanceYards = 100f,
            caliberName = "CAL_223_REM",
            unitSymbol = MeasurementUnit.INCHES.symbol,
            turretIncrementName = TurretIncrement.MOA_QUARTER.name,
            rifleName = "AR-15",
            bulletGrain = "55",
            velocityFps = "3200",
            distanceUnitName = DistanceUnit.YARDS.name
        )
        targetRepository.setActiveShootingProfile(profile)

        useCase(TurretIncrement.MIL_TENTH)

        val cal = activeSessionRepository.activeCalibration.value
        assertEquals(TurretIncrement.MIL_TENTH, cal.turretIncrement)

        val updatedProfile = targetRepository.activeProfile.value
        assertEquals(TurretIncrement.MIL_TENTH.name, updatedProfile?.turretIncrementName)

        val settings = userSettingsRepository.userSettingsFlow.value
        assertEquals(TurretIncrement.MIL_TENTH, settings.turretIncrement)
    }

    @Test
    fun `invoke with MOA_HALF when no active profile updates calibration and user settings`() = runTest {
        useCase(TurretIncrement.MOA_HALF)

        val cal = activeSessionRepository.activeCalibration.value
        assertEquals(TurretIncrement.MOA_HALF, cal.turretIncrement)

        val settings = userSettingsRepository.userSettingsFlow.value
        assertEquals(TurretIncrement.MOA_HALF, settings.turretIncrement)
    }
}
