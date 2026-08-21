package com.eli.testai.domain.usecase

import app.cash.turbine.test
import com.eli.testai.core.model.AmmoTrajectoryPreset
import com.eli.testai.core.model.BallisticTrajectoryParams
import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.ShotGroupResult
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.domain.repository.TargetRepository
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

private class FakeBallisticTargetRepo(
    private val activeFlow: MutableStateFlow<ShootingProfile?>
) : TargetRepository {
    override val activeProfile: Flow<ShootingProfile?> = activeFlow
    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())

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

@OptIn(ExperimentalCoroutinesApi::class)
class ObserveBallisticTrajectoryDataUseCaseTest {

    private val testDispatcher = StandardTestDispatcher()
    private val activeProfileFlow = MutableStateFlow<ShootingProfile?>(null)
    private val paramsFlow = MutableStateFlow(BallisticTrajectoryParams())

    private lateinit var useCase: ObserveBallisticTrajectoryDataUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val targetRepo = FakeBallisticTargetRepo(activeProfileFlow)
        val calculateUseCase = CalculateBallisticTrajectoryUseCase(testDispatcher)

        useCase = ObserveBallisticTrajectoryDataUseCase(
            observeActiveProfileUseCase = ObserveActiveProfileUseCase(targetRepo),
            calculateBallisticTrajectoryUseCase = calculateUseCase,
            defaultDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `emits trajectory calculation result on initial params`() = runTest {
        useCase(paramsFlow).test {
            val initial = awaitItem()
            assertNull(initial.activeProfile)
            assertNotNull(initial.trajectoryResult)
            assertEquals(100f, initial.trajectoryResult?.params?.zeroDistance ?: 0f, 0.1f)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits updated trajectory when params change`() = runTest {
        useCase(paramsFlow).test {
            val initial = awaitItem()
            assertNotNull(initial.trajectoryResult)

            paramsFlow.value = paramsFlow.value.copy(
                ammoPreset = AmmoTrajectoryPreset.WIN_308_M118LR,
                zeroDistance = 200f
            )

            val updated = awaitItem()
            assertEquals(200f, updated.trajectoryResult?.params?.zeroDistance ?: 0f, 0.1f)
            assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, updated.trajectoryResult?.params?.ammoPreset)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
