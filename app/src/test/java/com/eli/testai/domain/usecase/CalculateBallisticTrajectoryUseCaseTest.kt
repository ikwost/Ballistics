package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.BallisticTrajectoryParams
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.TrajectoryUnitSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalculateBallisticTrajectoryUseCaseTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var useCase: CalculateBallisticTrajectoryUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        useCase = CalculateBallisticTrajectoryUseCase(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `invoke calculates trajectory zero point with zero height deviation`() = runTest {
        val params = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            zeroDistance = 100f,
            unitSystem = TrajectoryUnitSystem.METRIC
        )

        val result = useCase(params)
        assertTrue(result is Result.Success)

        val trajectory = (result as Result.Success).data
        val zeroPoint = trajectory.points.find { it.isZeroDistance }

        assertNotNull("Zero point should be present in calculated points", zeroPoint)
        assertEquals(100f, zeroPoint!!.distance, 0.5f)
        assertEquals(0f, zeroPoint.deviationCm, 0.5f)
    }

    @Test
    fun `invoke calculates drop at 300m range`() = runTest {
        val params = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            zeroDistance = 100f,
            unitSystem = TrajectoryUnitSystem.METRIC
        )

        val result = useCase(params)
        assertTrue(result is Result.Success)

        val trajectory = (result as Result.Success).data
        val point300m = trajectory.points.find { kotlin.math.abs(it.distance - 300f) < 0.5f }

        assertNotNull("300m point should be calculated", point300m)
        assertTrue("Bullet at 300m should drop below line of sight (negative deviation)", point300m!!.deviationCm < 0f)
    }

    @Test
    fun `invoke handles custom inserted distance`() = runTest {
        val params = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            zeroDistance = 100f,
            unitSystem = TrajectoryUnitSystem.METRIC,
            customDistances = listOf(175f)
        )

        val result = useCase(params)
        assertTrue(result is Result.Success)

        val trajectory = (result as Result.Success).data
        val customPoint = trajectory.points.find { kotlin.math.abs(it.distance - 175f) < 0.5f }

        assertNotNull("Custom 175m distance point should be present", customPoint)
        assertTrue("175m point should be marked as custom", customPoint!!.isCustomDistance)
    }
}
