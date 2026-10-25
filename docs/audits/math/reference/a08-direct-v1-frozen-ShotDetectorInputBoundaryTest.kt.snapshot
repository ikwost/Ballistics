package com.eli.ballisticspec.shottimer.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier

class ShotDetectorInputBoundaryTest {
    private fun rejects(value: Float) {
        val detector = ShotDetector(); detector.sensitivityThreshold = .42f
        detector.sensitivityThreshold = value; assertEquals(.42f, detector.sensitivityThreshold, 0f)
        detector.sensitivityThreshold = .75f; assertEquals(.75f, detector.sensitivityThreshold, 0f)
    }
    @Test fun nanRetainsLastValidSensitivity() = rejects(Float.NaN)
    @Test fun positiveInfinityRetainsLastValidSensitivity() = rejects(Float.POSITIVE_INFINITY)
    @Test fun negativeInfinityRetainsLastValidSensitivity() = rejects(Float.NEGATIVE_INFINITY)
    @Test fun negativeLockoutRetainsLastValidValueAndRecovers() {
        val detector = ShotDetector(); detector.echoLockoutMs = 300
        detector.echoLockoutMs = -1; assertEquals(300, detector.echoLockoutMs)
        detector.echoLockoutMs = 0; assertEquals(0, detector.echoLockoutMs)
    }
    @Test fun allFiniteSensitivityValuesRemainAccepted() {
        val detector = ShotDetector()
        for (value in listOf(-Float.MAX_VALUE, -1f, -0f, 0f, Float.MIN_VALUE, Float.MAX_VALUE)) {
            detector.sensitivityThreshold = value; assertEquals(value.toBits(), detector.sensitivityThreshold.toBits())
        }
    }
    @Test fun allNonnegativeLockoutsRemainAccepted() {
        val detector = ShotDetector()
        for (value in listOf(0, 1, 50_000, Int.MAX_VALUE)) {
            detector.echoLockoutMs = value; assertEquals(value, detector.echoLockoutMs)
        }
    }
    @Test fun configurationBackingFieldsRemainVolatile() {
        for (name in listOf("sensitivityThreshold", "echoLockoutMs"))
            assertTrue(Modifier.isVolatile(ShotDetector::class.java.getDeclaredField(name).modifiers))
    }
}
