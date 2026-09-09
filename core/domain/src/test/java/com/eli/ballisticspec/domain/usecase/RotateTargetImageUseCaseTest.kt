package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.TargetCalibration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

class RotateTargetImageUseCaseTest {

    private lateinit var useCase: RotateTargetImageUseCase
    private val testCalibration = TargetCalibration(referenceP1 = null, referenceP2 = null)

    @Before
    fun setUp() {
        useCase = RotateTargetImageUseCase()
    }

    @Test
    fun `invoke increases rotation by 90 degrees clockwise`() {
        val result = useCase(
            currentRotationDegrees = 0f,
            calibration = testCalibration,
            groups = emptyList(),
            canvasWidth = 1000f,
            canvasHeight = 1000f
        )

        assertEquals(90f, result.newRotationDegrees, 0.01f)
        assertNotNull(result.calibration)
    }

    @Test
    fun `invoke wraps around 360 degrees rotation`() {
        val result = useCase(
            currentRotationDegrees = 270f,
            calibration = testCalibration,
            groups = emptyList(),
            canvasWidth = 1000f,
            canvasHeight = 1000f
        )

        assertEquals(0f, result.newRotationDegrees, 0.01f)
    }

    @Test
    fun `invoke handles empty or zero canvas bounds gracefully`() {
        val result = useCase(
            currentRotationDegrees = 90f,
            calibration = testCalibration,
            groups = emptyList(),
            canvasWidth = 0f,
            canvasHeight = 0f
        )

        assertEquals(180f, result.newRotationDegrees, 0.01f)
        assertEquals(testCalibration, result.calibration)
    }
}
