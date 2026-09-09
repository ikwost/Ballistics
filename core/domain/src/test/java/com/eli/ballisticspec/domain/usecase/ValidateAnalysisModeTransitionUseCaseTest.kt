package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ValidateAnalysisModeTransitionUseCaseTest {

    private lateinit var useCase: ValidateAnalysisModeTransitionUseCase

    @Before
    fun setUp() {
        useCase = ValidateAnalysisModeTransitionUseCase()
    }

    @Test
    fun `CALIBRATE_SCALE mode transition is always Valid`() {
        val calibration = TargetCalibration(referenceP1 = null, referenceP2 = null)
        val result = useCase(
            targetMode = AnalysisMode.CALIBRATE_SCALE,
            targetImageUri = null,
            calibration = calibration,
            activeGroup = null
        )
        assertEquals(ModeTransitionValidationResult.Valid, result)
    }

    @Test
    fun `SET_AIM_POINT returns RequiresScaleCalibration when image is null`() {
        val calibration = TargetCalibration(
            referenceP1 = PointF(100f, 100f),
            referenceP2 = PointF(200f, 100f)
        )
        val result = useCase(
            targetMode = AnalysisMode.SET_AIM_POINT,
            targetImageUri = null,
            calibration = calibration,
            activeGroup = null
        )
        assertEquals(ModeTransitionValidationResult.RequiresScaleCalibration, result)
    }

    @Test
    fun `SET_AIM_POINT returns RequiresScaleCalibration when reference points are missing`() {
        val calibration = TargetCalibration(
            referenceP1 = PointF(100f, 100f),
            referenceP2 = null
        )
        val result = useCase(
            targetMode = AnalysisMode.SET_AIM_POINT,
            targetImageUri = "file:///test/target.jpg",
            calibration = calibration,
            activeGroup = null
        )
        assertEquals(ModeTransitionValidationResult.RequiresScaleCalibration, result)
    }

    @Test
    fun `SET_AIM_POINT returns Valid when image and scale points are present`() {
        val calibration = TargetCalibration(
            referenceP1 = PointF(100f, 100f),
            referenceP2 = PointF(200f, 100f)
        )
        val result = useCase(
            targetMode = AnalysisMode.SET_AIM_POINT,
            targetImageUri = "file:///test/target.jpg",
            calibration = calibration,
            activeGroup = null
        )
        assertEquals(ModeTransitionValidationResult.Valid, result)
    }

    @Test
    fun `MARK_IMPACTS returns RequiresAimPoint when no aim point exists on group or calibration`() {
        val calibration = TargetCalibration(
            referenceP1 = PointF(100f, 100f),
            referenceP2 = PointF(200f, 100f),
            aimPoint = null
        )
        val group = ShotGroup(
            id = "g1",
            name = "Group A",
            colorHex = 0xFFFF0000,
            aimPoint = null
        )
        val result = useCase(
            targetMode = AnalysisMode.MARK_IMPACTS,
            targetImageUri = "file:///test/target.jpg",
            calibration = calibration,
            activeGroup = group
        )
        assertEquals(ModeTransitionValidationResult.RequiresAimPoint, result)
    }

    @Test
    fun `MARK_IMPACTS returns Valid when aim point is present on active group`() {
        val calibration = TargetCalibration(
            referenceP1 = PointF(100f, 100f),
            referenceP2 = PointF(200f, 100f),
            aimPoint = null
        )
        val group = ShotGroup(
            id = "g1",
            name = "Group A",
            colorHex = 0xFFFF0000,
            aimPoint = PointF(150f, 150f)
        )
        val result = useCase(
            targetMode = AnalysisMode.MARK_IMPACTS,
            targetImageUri = "file:///test/target.jpg",
            calibration = calibration,
            activeGroup = group
        )
        assertEquals(ModeTransitionValidationResult.Valid, result)
    }
}
