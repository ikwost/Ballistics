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
    fun rotatePoint_rotates90DegreesClockwiseAroundCanvasCenter() {
        val width = 1000f
        val height = 1000f

        // Point at (600, 400), center is (500, 500)
        // dx = +100, dy = -100 -> rotated (cx - dy, cy + dx) = (500 - (-100), 500 + 100) = (600, 600)
        val point = Offset(600f, 400f)
        val rotated = ImageTransformUtil.rotatePoint(point, width, height)

        assertNotNull(rotated)
        assertEquals(600f, rotated!!.x, 0.01f)
        assertEquals(600f, rotated.y, 0.01f)
    }

    @Test
    fun rotatePoint_returnsNullForNullPointOrInvalidBounds() {
        assertNull(ImageTransformUtil.rotatePoint(null, 1000f, 1000f))
        assertNull(ImageTransformUtil.rotatePoint(Offset(100f, 100f), 0f, 1000f))
        assertNull(ImageTransformUtil.rotatePoint(Offset(100f, 100f), 1000f, -10f))
    }

    @Test
    fun rotateCalibration_rotatesReferencePointsAndAimPoint() {
        val width = 1000f
        val height = 1000f

        val initialCalibration = TargetCalibration(
            referenceP1 = Offset(400f, 500f), // dx=-100, dy=0 -> (500, 400)
            referenceP2 = Offset(600f, 500f), // dx=+100, dy=0 -> (500, 600)
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            aimPoint = Offset(500f, 400f)     // dx=0, dy=-100 -> (600, 500)
        )

        val rotated = ImageTransformUtil.rotateCalibration(initialCalibration, width, height)

        assertEquals(Offset(500f, 400f), rotated.referenceP1)
        assertEquals(Offset(500f, 600f), rotated.referenceP2)
        assertEquals(Offset(600f, 500f), rotated.aimPoint)
    }

    @Test
    fun rotateGroups_rotatesAimPointAndImpactOffsets() {
        val width = 1000f
        val height = 1000f

        val groups = listOf(
            ShotGroup(
                id = "1",
                name = "A",
                colorHex = 0xFF0000FF,
                aimPoint = Offset(500f, 400f),
                impacts = listOf(
                    BulletImpact(id = "imp1", offset = Offset(400f, 500f))
                )
            )
        )

        val rotatedGroups = ImageTransformUtil.rotateGroups(groups, width, height)
        assertEquals(1, rotatedGroups.size)
        assertEquals(Offset(600f, 500f), rotatedGroups[0].aimPoint)
        assertEquals(Offset(500f, 400f), rotatedGroups[0].impacts[0].offset)
    }
}
