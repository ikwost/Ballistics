package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TargetMetadata
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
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

private class FakeUnitTargetRepository(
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

private class FakeUnitUserSettingsRepository(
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

class ChangeTargetMeasurementUnitUseCaseTest {

    private lateinit var activeSessionRepository: ActiveSessionRepository
    private lateinit var targetRepository: FakeUnitTargetRepository
    private lateinit var userSettingsRepository: FakeUnitUserSettingsRepository
    private lateinit var updateUnitPreferencesUseCase: UpdateUnitPreferencesUseCase
    private lateinit var useCase: ChangeTargetMeasurementUnitUseCase

    @Before
    fun setUp() {
        activeSessionRepository = FakeActiveSessionRepository()
        targetRepository = FakeUnitTargetRepository()
        userSettingsRepository = FakeUnitUserSettingsRepository()
        updateUnitPreferencesUseCase = UpdateUnitPreferencesUseCase(
            userSettingsRepository = userSettingsRepository,
            activeSessionRepository = activeSessionRepository,
            targetRepository = targetRepository
        )
        useCase = ChangeTargetMeasurementUnitUseCase(
            updateUnitPreferences = updateUnitPreferencesUseCase
        )
    }

    @Test
    fun `invoke with CENTIMETERS updates scale unit independently across calibration, profile, and settings`() = runTest {
        // Initial setup with Imperial profile
        val profile = ShootingProfile(
            id = "p1",
            title = "Test Rifle",
            distanceYards = 100f,
            caliberName = "CAL_223_REM",
            unitSymbol = MeasurementUnit.INCHES.symbol,
            turretIncrementName = "MOA_QUARTER",
            rifleName = "AR-15",
            bulletGrain = "55",
            velocityFps = "3200",
            distanceUnitName = DistanceUnit.YARDS.name
        )
        targetRepository.setActiveShootingProfile(profile)

        useCase(MeasurementUnit.CENTIMETERS)

        // Verify Active Session Calibration (scale unit changed, distance preserved)
        val cal = activeSessionRepository.activeCalibration.value
        assertEquals(MeasurementUnit.CENTIMETERS, cal.unit)
        assertEquals(DistanceUnit.YARDS, cal.distanceUnit)

        // Verify Active Profile
        val updatedProfile = targetRepository.activeProfile.value
        assertEquals(MeasurementUnit.CENTIMETERS.symbol, updatedProfile?.unitSymbol)
        assertEquals(DistanceUnit.YARDS.name, updatedProfile?.distanceUnitName)

        // Verify User Settings
        val settings = userSettingsRepository.userSettingsFlow.value
        assertEquals(MeasurementUnit.CENTIMETERS, settings.scaleUnit)
        assertEquals(DistanceUnit.YARDS, settings.distanceUnit)
    }

    @Test
    fun `invoke with INCHES when no active profile updates calibration and user settings`() = runTest {
        useCase(MeasurementUnit.INCHES)

        val cal = activeSessionRepository.activeCalibration.value
        assertEquals(MeasurementUnit.INCHES, cal.unit)

        val settings = userSettingsRepository.userSettingsFlow.value
        assertEquals(MeasurementUnit.INCHES, settings.scaleUnit)
    }

    @Test
    fun `changing inches to centimetres preserves reference length in physical space`() = runTest {
        activeSessionRepository.updateCalibration(
            TargetCalibration(referenceLength = 1f, unit = MeasurementUnit.INCHES)
        )

        useCase(MeasurementUnit.CENTIMETERS)

        val calibration = activeSessionRepository.activeCalibration.value
        assertEquals(MeasurementUnit.CENTIMETERS, calibration.unit)
        assertEquals(2.54f, calibration.referenceLength, 0.0001f)
        assertEquals(1f, calibration.referenceLengthInches, 0.0001f)
    }

    @Test
    fun `changing feet per second to metres per second preserves velocity values`() = runTest {
        activeSessionRepository.updateCalibration(
            TargetCalibration(
                velocityUnit = VelocityUnit.FEET_PER_SECOND,
                metadata = TargetMetadata(bulletGrain = "", velocityFps = "3000")
            )
        )
        targetRepository.setActiveShootingProfile(
            ShootingProfile(
                id = "velocity-profile",
                title = "Velocity",
                distanceYards = 100f,
                caliberName = "CAL_308_WIN",
                unitSymbol = MeasurementUnit.INCHES.symbol,
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Rifle",
                bulletGrain = "175",
                velocityFps = "3000",
                velocityUnitName = VelocityUnit.FEET_PER_SECOND.name
            )
        )

        updateUnitPreferencesUseCase { it.copy(velocityUnit = VelocityUnit.METERS_PER_SECOND) }

        val calibration = activeSessionRepository.activeCalibration.value
        assertEquals(VelocityUnit.METERS_PER_SECOND, calibration.velocityUnit)
        assertEquals(914.4f, calibration.metadata.velocityFps.toFloat(), 0.001f)
        val profile = targetRepository.activeProfile.value!!
        assertEquals(VelocityUnit.METERS_PER_SECOND.name, profile.velocityUnitName)
        assertEquals(914.4f, profile.velocityFps.toFloat(), 0.001f)
    }
}
