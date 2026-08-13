package com.eli.testai.domain.util

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ImageTransformUtilTest {

    @Test
    fun rotatePoint_rotates90DegreesClockwiseNormalized() {
        // Point at (0.6, 0.4) -> rotated (1 - 0.4, 0.6) = (0.6, 0.6)
        val point = Offset(0.6f, 0.4f)
        val rotated = ImageTransformUtil.rotatePoint(point)

        assertNotNull(rotated)
        assertEquals(0.6f, rotated!!.x, 0.01f)
        assertEquals(0.6f, rotated.y, 0.01f)
    }

    @Test
    fun rotatePoint_returnsNullForNullPoint() {
        assertNull(ImageTransformUtil.rotatePoint(null))
    }

    @Test
    fun rotateCalibration_rotatesReferencePointsAndAimPoint() {
        val initialCalibration = TargetCalibration(
            referenceP1 = Offset(0.4f, 0.5f), // rotated -> (0.5, 0.4)
            referenceP2 = Offset(0.6f, 0.5f), // rotated -> (0.5, 0.6)
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            aimPoint = Offset(0.5f, 0.4f)     // rotated -> (0.6, 0.5)
        )

        val rotated = ImageTransformUtil.rotateCalibration(initialCalibration)

        assertEquals(Offset(0.5f, 0.4f), rotated.referenceP1)
        assertEquals(Offset(0.5f, 0.6f), rotated.referenceP2)
        assertEquals(Offset(0.6f, 0.5f), rotated.aimPoint)
    }

    @Test
    fun rotateGroups_rotatesAimPointAndImpactOffsets() {
        val groups = listOf(
            ShotGroup(
                id = "1",
                name = "A",
                colorHex = 0xFF0000FF,
                aimPoint = Offset(0.5f, 0.4f),
                impacts = listOf(
                    BulletImpact(id = "imp1", offset = Offset(0.4f, 0.5f))
                )
            )
        )

        val rotatedGroups = ImageTransformUtil.rotateGroups(groups)
        assertEquals(1, rotatedGroups.size)
        assertEquals(Offset(0.6f, 0.5f), rotatedGroups[0].aimPoint)
        assertEquals(Offset(0.5f, 0.4f), rotatedGroups[0].impacts[0].offset)
    }
}
