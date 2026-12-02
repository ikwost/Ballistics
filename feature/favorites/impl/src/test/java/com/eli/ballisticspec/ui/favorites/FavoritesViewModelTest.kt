package com.eli.ballisticspec.ui.favorites

import androidx.lifecycle.SavedStateHandle
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.GetFavoritesUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class TestTargetRepository : TargetRepository {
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

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: TestTargetRepository
    private lateinit var viewModel: FavoritesViewModel

    private class FakeUserSettingsRepository : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
        private val _settings = MutableStateFlow(com.eli.ballisticspec.core.model.UserSettings())
        override val userSettings: Flow<com.eli.ballisticspec.core.model.UserSettings> = _settings
        override suspend fun updateSettings(transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings) {
            _settings.value = transform(_settings.value)
        }
        override suspend fun resetToDefaults() {
            _settings.value = com.eli.ballisticspec.core.model.UserSettings()
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = TestTargetRepository()
        val settingsRepo = FakeUserSettingsRepository()
        val activeSessionRepo = com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository()
        val getFavoritesUseCase = GetFavoritesUseCase(repository)
        val selectActiveProfileUseCase = SelectActiveProfileUseCase(repository, settingsRepo, activeSessionRepo)
        val deleteFavoriteProfileUseCase = DeleteFavoriteProfileUseCase(repository, selectActiveProfileUseCase)

        viewModel = FavoritesViewModel(
            useCases = FavoritesUseCases(
                getFavorites = getFavoritesUseCase,
                selectActiveProfile = selectActiveProfileUseCase,
                deleteFavoriteProfile = deleteFavoriteProfileUseCase
            ),
            savedStateHandle = SavedStateHandle()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `delete profile removes it from repository`() = runTest {
        val testProfile = ShootingProfile(
            id = "test_profile_id",
            title = "Test Profile",
            isActive = false,
            distanceYards = 100f,
            caliberName = ".308 Win",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA",
            rifleName = "Test Rifle",
            bulletGrain = "168",
            velocityFps = "2600"
        )
        repository.items.add(testProfile)
        
        viewModel.onAction(FavoritesUiAction.DeleteProfile(testProfile.id))
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(repository.items.isEmpty())
    }

    @Test
    fun `select profile shows profile applied snackbar`() = runTest {
        val testProfile = ShootingProfile(
            id = "test_profile_1",
            title = "Precision .308",
            isActive = false,
            distanceYards = 100f,
            caliberName = ".308 Win",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA",
            rifleName = "Test Rifle",
            bulletGrain = "168",
            velocityFps = "2600"
        )

        viewModel.onAction(FavoritesUiAction.SelectProfile(testProfile))
        testDispatcher.scheduler.advanceUntilIdle()

        val messages = viewModel.messageManager.messages.first()
        assertEquals(1, messages.size)
        assertEquals(AppSnackbar.Favorites.ProfileApplied("Precision .308"), messages[0].snackbar)
    }
}
