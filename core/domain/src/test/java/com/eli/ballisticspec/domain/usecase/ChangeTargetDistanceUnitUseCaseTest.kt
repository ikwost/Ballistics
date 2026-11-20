package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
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

private class FakeDistanceTargetRepository(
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

private class FakeDistanceUserSettingsRepository(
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

class ChangeTargetDistanceUnitUseCaseTest {

    private lateinit var activeSessionRepository: ActiveSessionRepository
    private lateinit var targetRepository: FakeDistanceTargetRepository
    private lateinit var userSettingsRepository: FakeDistanceUserSettingsRepository
    private lateinit var updateUnitPreferencesUseCase: UpdateUnitPreferencesUseCase
    private lateinit var useCase: ChangeTargetDistanceUnitUseCase

    @Before
    fun setUp() {
        activeSessionRepository = FakeActiveSessionRepository()
        targetRepository = FakeDistanceTargetRepository()
        userSettingsRepository = FakeDistanceUserSettingsRepository()
        updateUnitPreferencesUseCase = UpdateUnitPreferencesUseCase(
            userSettingsRepository = userSettingsRepository,
            activeSessionRepository = activeSessionRepository,
            targetRepository = targetRepository
        )
        useCase = ChangeTargetDistanceUnitUseCase(
            updateUnitPreferences = updateUnitPreferencesUseCase
        )
    }

    @Test
    fun `invoke with METERS updates distance unit independently across calibration, profile, and settings`() = runTest {
        val profile = ShootingProfile(
            id = "p1",
            title = "Precision Rifle",
            distanceYards = 100f,
            caliberName = "CAL_308_WIN",
            unitSymbol = MeasurementUnit.INCHES.symbol,
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Tikka T3x",
            bulletGrain = "175",
            velocityFps = "2600",
            distanceUnitName = DistanceUnit.YARDS.name
        )
        targetRepository.setActiveShootingProfile(profile)

        useCase(DistanceUnit.METERS)

        val cal = activeSessionRepository.activeCalibration.value
        assertEquals(DistanceUnit.METERS, cal.distanceUnit)
        assertEquals(MeasurementUnit.INCHES, cal.unit) // scaleUnit preserved

        val updatedProfile = targetRepository.activeProfile.value
        assertEquals(DistanceUnit.METERS.name, updatedProfile?.distanceUnitName)
        assertEquals(MeasurementUnit.INCHES.symbol, updatedProfile?.unitSymbol) // scale preserved

        val settings = userSettingsRepository.userSettingsFlow.value
        assertEquals(DistanceUnit.METERS, settings.distanceUnit)
        assertEquals(MeasurementUnit.INCHES, settings.scaleUnit)
    }

    @Test
    fun `changing yards to metres preserves physical calibration and profile distances`() = runTest {
        activeSessionRepository.updateCalibration(
            TargetCalibration(distanceUnit = DistanceUnit.YARDS, distanceValue = 200f, zeroDistanceValue = 200f)
        )
        targetRepository.setActiveShootingProfile(
            ShootingProfile(
                id = "physical-distance",
                title = "Physical distance",
                distanceYards = 200f,
                caliberName = "CAL_308_WIN",
                unitSymbol = MeasurementUnit.INCHES.symbol,
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Rifle",
                bulletGrain = "175",
                velocityFps = "2600",
                distanceUnitName = DistanceUnit.YARDS.name,
                zeroDistanceYards = 200f
            )
        )

        useCase(DistanceUnit.METERS)

        val calibration = activeSessionRepository.activeCalibration.value
        assertEquals(182.88f, calibration.distanceValue, 0.001f)
        assertEquals(182.88f, calibration.zeroDistanceValue, 0.001f)
        val profile = targetRepository.activeProfile.value!!
        assertEquals(182.88f, profile.distanceYards, 0.001f)
        assertEquals(182.88f, profile.zeroDistanceYards, 0.001f)
        assertEquals(DistanceUnit.METERS.name, profile.distanceUnitName)
    }

    @Test
    fun `changing yards to metres keeps default 100 calibration and profile distances at 100`() = runTest {
        activeSessionRepository.updateCalibration(
            TargetCalibration(distanceUnit = DistanceUnit.YARDS, distanceValue = 100f, zeroDistanceValue = 100f)
        )
        targetRepository.setActiveShootingProfile(
            ShootingProfile(
                id = "default-distance",
                title = "Default distance",
                distanceYards = 100f,
                caliberName = "CAL_308_WIN",
                unitSymbol = MeasurementUnit.INCHES.symbol,
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Rifle",
                bulletGrain = "175",
                velocityFps = "2600",
                distanceUnitName = DistanceUnit.YARDS.name,
                zeroDistanceYards = 100f
            )
        )

        useCase(DistanceUnit.METERS)

        val calibration = activeSessionRepository.activeCalibration.value
        assertEquals(100f, calibration.distanceValue, 0.001f)
        assertEquals(100f, calibration.zeroDistanceValue, 0.001f)
        val profile = targetRepository.activeProfile.value!!
        assertEquals(100f, profile.distanceYards, 0.001f)
        assertEquals(100f, profile.zeroDistanceYards, 0.001f)
        assertEquals(DistanceUnit.METERS.name, profile.distanceUnitName)
    }

    @Test
    fun `invoke with YARDS updates calibration and user settings distanceUnit`() = runTest {
        useCase(DistanceUnit.YARDS)

        val cal = activeSessionRepository.activeCalibration.value
        assertEquals(DistanceUnit.YARDS, cal.distanceUnit)

        val settings = userSettingsRepository.userSettingsFlow.value
        assertEquals(DistanceUnit.YARDS, settings.distanceUnit)
    }
}
