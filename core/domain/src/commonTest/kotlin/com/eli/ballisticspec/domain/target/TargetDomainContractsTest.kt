package com.eli.ballisticspec.domain.target

import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.PointF
import kotlinx.collections.immutable.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TargetDomainContractsTest {

    @Test
    fun aspectRatioGuardsInvalidValuesAndPreservesIdentityWhenUnchanged() {
        val base = TargetSessionState()
        assertTrue(base.withImageAspectRatio(1.0f) === base)
        assertTrue(base.withImageAspectRatio(0.0049f) === base)
        assertTrue(base.withImageAspectRatio(-1f) === base)
        assertTrue(base.withImageAspectRatio(Float.NaN) === base)
        assertTrue(base.withImageAspectRatio(Float.POSITIVE_INFINITY) === base)

        val minValid = base.withImageAspectRatio(TargetSessionState.MIN_ASPECT_RATIO)
        assertEquals(TargetSessionState.MIN_ASPECT_RATIO, minValid.aspectRatio)
    }

    @Test
    fun imageUriRotationPromotionAndCalibrationResetFollowSessionRules() {
        val initial = TargetSessionState(targetImageUri = "file:///one.jpg")
            .withImageAspectRatio(1.5f)
            .copy(
                imageRotationDegrees = 90f,
                calibration = TargetSessionState.defaultCalibration().copy(
                    referenceP1 = PointF(0.2f, 0.2f),
                    referenceP2 = PointF(0.8f, 0.8f),
                    aimPoint = PointF(0.5f, 0.5f),
                    distanceValue = 250f
                ),
                groups = initialImpactsFixture()
            )

        // Reset calibration preserves image URI, rotation, aspect, and scalar distance while clearing geometry/groups.
        val reset = initial.withResetCalibration()
        assertEquals("file:///one.jpg", reset.targetImageUri)
        assertEquals(90f, reset.imageRotationDegrees)
        assertEquals(1.5f, reset.aspectRatio)
        assertEquals(250f, reset.calibration.distanceValue)
        assertNull(reset.calibration.referenceP1)
        assertNull(reset.calibration.referenceP2)
        assertNull(reset.calibration.aimPoint)
        assertEquals(1, reset.groups.size)
        assertTrue(reset.groups.first().impacts.isEmpty())

        // Promoting image copy updates URI without disturbing calibration, rotation, aspect, or groups.
        val promoted = initial.withPromotedTargetImageCopy("file:///persisted.jpg")
        assertEquals("file:///persisted.jpg", promoted.targetImageUri)
        assertEquals(90f, promoted.imageRotationDegrees)
        assertEquals(1.5f, promoted.aspectRatio)
        assertEquals(initial.calibration, promoted.calibration)
        assertEquals(initial.groups, promoted.groups)

        // Setting the same URI zeroes rotation while retaining calibration/aspect/groups.
        val reselectedSame = initial.withTargetImageUri("file:///one.jpg")
        assertEquals(0f, reselectedSame.imageRotationDegrees)
        assertEquals(1.5f, reselectedSame.aspectRatio)
        assertEquals(initial.calibration, reselectedSame.calibration)

        // Setting a distinct URI resets calibration, groups, rotation, and aspect ratio.
        val replaced = initial.withTargetImageUri("file:///two.jpg")
        assertEquals("file:///two.jpg", replaced.targetImageUri)
        assertEquals(0f, replaced.imageRotationDegrees)
        assertEquals(1.0f, replaced.aspectRatio)
        assertNull(replaced.calibration.referenceP1)
        assertTrue(replaced.groups.first().impacts.isEmpty())

        val cleared = initial.withClearedTargetImage()
        assertNull(cleared.targetImageUri)
        assertEquals(0f, cleared.imageRotationDegrees)
        assertEquals(1.0f, cleared.aspectRatio)
        assertNull(cleared.calibration.referenceP1)
        assertNotEquals(initial.groups, cleared.groups)
    }

    @Test
    fun groupStringingClassifierFollowsT19Thresholds() {
        assertNull(GroupStringingClassifier.classify(2.0f, 0.5f, shotCount = 2))
        assertNull(GroupStringingClassifier.classify(0.01f, 0.01f, shotCount = 5))
        assertNull(GroupStringingClassifier.classify(Float.NaN, 1.0f, shotCount = 5))
        assertNull(GroupStringingClassifier.classify(1.0f, Float.POSITIVE_INFINITY, shotCount = 5))

        assertEquals(
            GroupStringingDiagnosis.VERTICAL_STRINGING,
            GroupStringingClassifier.classify(1.0f, 1.61f, shotCount = 3)
        )
        assertEquals(
            GroupStringingDiagnosis.HORIZONTAL_STRINGING,
            GroupStringingClassifier.classify(1.61f, 1.0f, shotCount = 4)
        )
        assertEquals(
            GroupStringingDiagnosis.UNIFORM,
            GroupStringingClassifier.classify(1.0f, 1.6f, shotCount = 5)
        )
        assertEquals(
            GroupStringingDiagnosis.UNIFORM,
            GroupStringingClassifier.classify(1.2f, 1.1f, shotCount = 5)
        )
    }

    private fun initialImpactsFixture() =
        TargetSessionState().groups.map {
            it.copy(impacts = persistentListOf(BulletImpact("1", PointF(0.4f, 0.4f))))
        }
}
