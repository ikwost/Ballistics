package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.util.BallisticTrajectoryMath
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.CancellationException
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
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalculateBallisticTrajectoryUseCaseTest {

    @Test
    fun `cancellation from calculation is propagated rather than converted to failure`() = runTest {
        mockkObject(BallisticTrajectoryMath)
        try {
            every { BallisticTrajectoryMath.calculateTrajectory(any()) } throws CancellationException("obsolete")
            try {
                useCase(BallisticTrajectoryParams())
                fail("Expected calculation cancellation")
            } catch (error: CancellationException) {
                assertEquals("obsolete", error.message)
            }
        } finally {
            unmockkObject(BallisticTrajectoryMath)
        }
    }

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
            unitSystem = MeasurementUnitSystem.METRIC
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
            unitSystem = MeasurementUnitSystem.METRIC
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
            unitSystem = MeasurementUnitSystem.METRIC,
            customDistances = listOf(175f)
        )

        val result = useCase(params)
        assertTrue(result is Result.Success)

        val trajectory = (result as Result.Success).data
        val customPoint = trajectory.points.find { kotlin.math.abs(it.distance - 175f) < 0.5f }

        assertNotNull("Custom 175m distance point should be present", customPoint)
        assertTrue("175m point should be marked as custom", customPoint!!.isCustomDistance)
    }

    @Test
    fun `invoke calculates trajectory accurately in Imperial mode without distance truncation`() = runTest {
        val params = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            zeroDistance = 100f,
            unitSystem = MeasurementUnitSystem.IMPERIAL,
            customDistances = listOf(175f)
        )

        val result = useCase(params)
        assertTrue(result is Result.Success)

        val trajectory = (result as Result.Success).data
        val distances = trajectory.points.map { it.distance }
        // Verify exact yard distances: 25, 50, 100, 175, 200, 300 (not 24, 49, 99, 174, 199, 299)
        assertEquals(listOf(25f, 50f, 100f, 175f, 200f, 300f), distances)
        assertEquals(100f, trajectory.farZeroDistance, 0.001f)

        val zeroPoint = trajectory.points.first { it.distance == 100f }
        assertTrue(zeroPoint.isZeroDistance)
        assertEquals(0f, zeroPoint.deviationInches, 0.5f)

        val customPoint = trajectory.points.first { it.distance == 175f }
        assertTrue(customPoint.isCustomDistance)
    }
}
