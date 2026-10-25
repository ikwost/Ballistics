package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.TargetCalibration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class PlaceCalibrationPointUseCaseTest {

    private lateinit var useCase: PlaceCalibrationPointUseCase

    @Before
    fun setUp() {
        useCase = PlaceCalibrationPointUseCase()
    }

    @Test
    fun `places referenceP1 when calibration has no points`() {
        val initial = TargetCalibration()
        val tap = PointF(0.2f, 0.3f)

        val result = useCase(initial, tap)

        assertEquals(tap, result.referenceP1)
        assertNull(result.referenceP2)
    }

    @Test
    fun `places referenceP2 when only referenceP1 exists`() {
        val p1 = PointF(0.2f, 0.3f)
        val initial = TargetCalibration(referenceP1 = p1)
        val tap = PointF(0.8f, 0.7f)

        val result = useCase(initial, tap)

        assertEquals(p1, result.referenceP1)
        assertEquals(tap, result.referenceP2)
    }

    @Test
    fun `updates referenceP1 when tap is closer to P1`() {
        val p1 = PointF(0.2f, 0.2f)
        val p2 = PointF(0.8f, 0.8f)
        val initial = TargetCalibration(referenceP1 = p1, referenceP2 = p2)
        val tapCloserToP1 = PointF(0.25f, 0.25f)

        val result = useCase(initial, tapCloserToP1)

        assertEquals(tapCloserToP1, result.referenceP1)
        assertEquals(p2, result.referenceP2)
    }

    @Test
    fun `updates referenceP2 when tap is closer to P2`() {
        val p1 = PointF(0.2f, 0.2f)
        val p2 = PointF(0.8f, 0.8f)
        val initial = TargetCalibration(referenceP1 = p1, referenceP2 = p2)
        val tapCloserToP2 = PointF(0.75f, 0.75f)

        val result = useCase(initial, tapCloserToP2)

        assertEquals(p1, result.referenceP1)
        assertEquals(tapCloserToP2, result.referenceP2)
    }
}
