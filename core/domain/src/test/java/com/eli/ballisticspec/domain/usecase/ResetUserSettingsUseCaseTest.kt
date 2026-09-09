package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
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

private class FakeResetUserSettingsRepository : UserSettingsRepository {
    private val _settings = MutableStateFlow(UserSettings())
    override val userSettings: StateFlow<UserSettings> = _settings
    var resetCalledCount = 0

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        _settings.value = transform(_settings.value)
    }

    override suspend fun resetToDefaults() {
        resetCalledCount++
        _settings.value = UserSettings()
    }
}

private class FakeTargetRepository : TargetRepository {
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())
    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    override suspend fun saveTargetSession(calibration: TargetCalibration, activeResult: ShotGroupResult?, groups: List<ShotGroup>): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
}

class ResetUserSettingsUseCaseTest {

    private lateinit var userSettingsRepo: FakeResetUserSettingsRepository
    private lateinit var activeSessionRepo: ActiveSessionRepository
    private lateinit var targetRepo: TargetRepository
    private lateinit var updateUnitPreferencesUseCase: UpdateUnitPreferencesUseCase
    private lateinit var useCase: ResetUserSettingsUseCase

    @Before
    fun setUp() {
        userSettingsRepo = FakeResetUserSettingsRepository()
        activeSessionRepo = FakeActiveSessionRepository()
        targetRepo = FakeTargetRepository()
        updateUnitPreferencesUseCase = UpdateUnitPreferencesUseCase(
            userSettingsRepository = userSettingsRepo,
            activeSessionRepository = activeSessionRepo,
            targetRepository = targetRepo
        )
        useCase = ResetUserSettingsUseCase(
            repository = userSettingsRepo,
            updateUnitPreferences = updateUnitPreferencesUseCase
        )
    }

    @Test
    fun invoke_calls_resetToDefaults_on_repository_and_syncs_units() = runTest {
        userSettingsRepo.updateSettings {
            it.copy(
                unitSystem = MeasurementUnitSystem.METRIC,
                scaleUnit = MeasurementUnit.CENTIMETERS,
                shotDotStyle = ShotDotStyle.SOLID_BULLET_HOLE
            )
        }
        assertEquals(MeasurementUnitSystem.METRIC, userSettingsRepo.userSettings.value.unitSystem)

        useCase()

        assertEquals(1, userSettingsRepo.resetCalledCount)
        assertEquals(MeasurementUnitSystem.IMPERIAL, userSettingsRepo.userSettings.value.unitSystem)
        assertEquals(MeasurementUnit.INCHES, activeSessionRepo.activeCalibration.value.unit)
    }
}
