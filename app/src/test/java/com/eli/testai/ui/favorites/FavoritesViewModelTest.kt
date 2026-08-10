package com.eli.testai.ui.favorites

import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    val items = mutableListOf<TargetAnalysisEntity>()
    private val flow = MutableStateFlow<List<TargetAnalysisEntity>>(emptyList())
    private val _activeProfile = MutableStateFlow<TargetAnalysisEntity?>(null)
    override val activeProfile: StateFlow<TargetAnalysisEntity?> = _activeProfile

    override suspend fun setActiveProfile(profile: TargetAnalysisEntity?) {
        _activeProfile.value = profile
    }

    override fun getTargetAnalyses(): Flow<List<TargetAnalysisEntity>> = flow

    override suspend fun saveTargetAnalysis(analysis: TargetAnalysisEntity): Result<Unit, DataError.LocalDatabase> {
        items.removeAll { it.id == analysis.id }
        items.add(analysis)
        flow.value = items.toList()
        _activeProfile.value = analysis
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        return Result.Success(Unit)
    }

    override suspend fun deleteTargetAnalysis(id: String): Result<Unit, DataError.LocalDatabase> {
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

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = TestTargetRepository()
        viewModel = FavoritesViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun saveProfile_succeeds_for_unique_name() = runTest {
        val input = ProfileInput(
            title = "Custom .308 Rifle",
            distanceYards = 200f,
            caliberName = ".308 Win / 7.62mm NATO",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Remington 700",
            bulletGrain = "168",
            velocityFps = "2650"
        )
        val result = viewModel.saveProfile(input)

        assertTrue(result is Result.Success)
        assertEquals(1, repository.items.size)
        assertEquals("Custom .308 Rifle", repository.items[0].title)
        assertTrue(repository.items[0].isActive)
    }

    @Test
    fun saveProfile_fails_on_empty_name() = runTest {
        val input = ProfileInput(
            title = "   ",
            distanceYards = 100f,
            caliberName = ".223 Rem / 5.56mm",
            unitSymbol = "INCHES",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "Alpha",
            bulletGrain = "55",
            velocityFps = "3000"
        )

        val result = viewModel.saveProfile(input)
        assertTrue(result is Result.Error)
        assertEquals(ProfileSaveError.EmptyTitle, (result as Result.Error).error)
    }

    @Test
    fun saveProfile_fails_on_duplicate_name_case_insensitive() = runTest {
        viewModel.saveProfile(
            ProfileInput(
                title = "Alpha Rifle",
                distanceYards = 100f,
                caliberName = ".223 Rem / 5.56mm",
                unitSymbol = "INCHES",
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Alpha",
                bulletGrain = "55",
                velocityFps = "3000"
            )
        )

        val duplicateResult = viewModel.saveProfile(
            ProfileInput(
                title = "alpha rifle",
                distanceYards = 200f,
                caliberName = ".308 Win / 7.62mm NATO",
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
    fun deleteProfile_removes_profile_from_repository() = runTest {
        viewModel.saveProfile(
            ProfileInput(
                title = "Profile To Delete",
                distanceYards = 100f,
                caliberName = ".223 Rem / 5.56mm",
                unitSymbol = "INCHES",
                turretIncrementName = "MOA_QUARTER",
                rifleName = "Test Rifle",
                bulletGrain = "55",
                velocityFps = "3000"
            )
        )

        val profileId = repository.items[0].id
        viewModel.deleteProfile(profileId)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(repository.items.isEmpty())
    }
}
