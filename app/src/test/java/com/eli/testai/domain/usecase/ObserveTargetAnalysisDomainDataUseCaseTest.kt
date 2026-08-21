package com.eli.testai.domain.usecase

import app.cash.turbine.test
import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.ShotGroupResult
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.UserSettings
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.repository.UserSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeTargetRepo(
    private val activeFlow: MutableStateFlow<ShootingProfile?>,
    private val profilesFlow: MutableStateFlow<List<ShootingProfile>>
) : TargetRepository {
    override val activeProfile: Flow<ShootingProfile?> = activeFlow
    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = profilesFlow

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        activeFlow.value = profile
    }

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

private class FakeUserSettingsRepo(
    private val settingsFlow: MutableStateFlow<UserSettings>
) : UserSettingsRepository {
    override val userSettings: Flow<UserSettings> = settingsFlow
    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        settingsFlow.value = transform(settingsFlow.value)
    }
    override suspend fun resetToDefaults() {
        settingsFlow.value = UserSettings()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveTargetAnalysisDomainDataUseCaseTest {

    private val testDispatcher = StandardTestDispatcher()
    private val activeProfileFlow = MutableStateFlow<ShootingProfile?>(null)
    private val profilesFlow = MutableStateFlow<List<ShootingProfile>>(emptyList())
    private val userSettingsFlow = MutableStateFlow(UserSettings())

    private lateinit var useCase: ObserveTargetAnalysisDomainDataUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val targetRepo = FakeTargetRepo(activeProfileFlow, profilesFlow)
        val settingsRepo = FakeUserSettingsRepo(userSettingsFlow)

        useCase = ObserveTargetAnalysisDomainDataUseCase(
            observeActiveProfileUseCase = ObserveActiveProfileUseCase(targetRepo),
            observeUserSettingsUseCase = ObserveUserSettingsUseCase(settingsRepo),
            getShootingProfilesUseCase = GetShootingProfilesUseCase(targetRepo),
            defaultDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `emits default domain data when no profiles exist`() = runTest {
        useCase().test {
            val initial = awaitItem()
            assertNull(initial.activeProfile)
            assertFalse(initial.hasSavedProfiles)
            assertEquals(UserSettings(), initial.userSettings)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits updated domain data when active profile or settings change`() = runTest {
        val testProfile = ShootingProfile(
            id = "prof-1",
            title = "Test Rifle",
            distanceYards = 100f,
            caliberName = ".223 Rem",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "AR-15 Custom",
            bulletGrain = "55",
            velocityFps = "3200",
            timestampEpochMillis = 1000L
        )

        useCase().test {
            val initial = awaitItem()
            assertNull(initial.activeProfile)

            // Update active profile and profile list
            profilesFlow.value = listOf(testProfile)
            activeProfileFlow.value = testProfile

            val updated = awaitItem()
            assertEquals("prof-1", updated.activeProfile?.id)
            assertTrue(updated.hasSavedProfiles)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
